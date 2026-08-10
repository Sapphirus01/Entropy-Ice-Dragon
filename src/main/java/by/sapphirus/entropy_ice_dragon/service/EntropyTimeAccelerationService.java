package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Reusable, bounded server-side acceleration for processing blocks and tagged crops. */
public final class EntropyTimeAccelerationService {
  public static final TagKey<net.minecraft.world.level.block.Block> ACCELERATED_CROPS =
      TagKey.create(Registries.BLOCK, Entropy_ice_dragon.addonId("entropy_time_accelerated_crops"));

  private static final int SCAN_BUDGET_PER_PLAYER = 2_048;
  private static final int GLOBAL_SCAN_BUDGET_PER_TICK = 8_192;
  private static final int MAX_SCAN_CURSOR_STEPS_MULTIPLIER = 8;
  private static final int MAX_BLOCK_ENTITIES_PER_PLAYER = 256;
  private static final int MAX_CROPS_PER_PLAYER = 1_024;
  private static final int VISIBILITY_RECHECK_INTERVAL = 10;
  private static final int PROGRESS_STATE_TTL = 200;
  private static final double MOVEMENT_INVALIDATION_DISTANCE_SQUARED = 1.0;
  private static final double TURN_INVALIDATION_COSINE = Math.cos(Math.toRadians(8.0));
  private static final Map<UUID, PlayerScan> PLAYER_SCANS = new HashMap<>();
  private static final Map<TargetKey, ProgressState> PROGRESS = new HashMap<>();
  private static long globalBudgetTick = Long.MIN_VALUE;
  private static int globalBudgetUsed;

  private EntropyTimeAccelerationService() {}

  public static void tick(
      ServerPlayer player,
      EntropyBreathCone cone,
      double processingAccelerationRate,
      double cropAccelerationRate) {
    ServerLevel level = player.serverLevel();
    long gameTime = level.getGameTime();
    PlayerScan scan = PLAYER_SCANS.get(player.getUUID());
    if (scan == null || scan.needsReset(level, cone)) {
      if (scan != null) {
        PLAYER_SCANS.remove(player.getUUID());
        clearUnsharedProgress(scan);
      }
      scan = new PlayerScan(level, cone);
      PLAYER_SCANS.put(player.getUUID(), scan);
    }

    int allowance = claimScanAllowance(gameTime);
    if (allowance > 0) {
      int consumed = scan.scanCrops(level, player, cone, allowance);
      globalBudgetUsed += consumed;
    }

    accelerateBlockEntities(level, player, cone, processingAccelerationRate, gameTime);
    accelerateCrops(level, player, cone, scan, cropAccelerationRate, gameTime);
    if (gameTime % 100L == 0L) {
      PROGRESS
          .entrySet()
          .removeIf(entry -> gameTime - entry.getValue().lastTouchedTick > PROGRESS_STATE_TTL);
    }
  }

  public static void stop(UUID playerId) {
    PlayerScan removed = PLAYER_SCANS.remove(playerId);
    if (removed != null) {
      clearUnsharedProgress(removed);
    }
  }

  private static void clearUnsharedProgress(PlayerScan removed) {
    for (BlockPos pos : removed.crops.keySet()) {
      if (PLAYER_SCANS.values().stream()
          .noneMatch(
              scan -> scan.dimension.equals(removed.dimension) && scan.crops.containsKey(pos))) {
        clearProgress(removed.dimension, pos, TargetKind.CROP);
      }
    }
  }

  private static int claimScanAllowance(long gameTime) {
    if (globalBudgetTick != gameTime) {
      globalBudgetTick = gameTime;
      globalBudgetUsed = 0;
    }
    return Math.min(
        SCAN_BUDGET_PER_PLAYER, Math.max(0, GLOBAL_SCAN_BUDGET_PER_TICK - globalBudgetUsed));
  }

  private static void accelerateBlockEntities(
      ServerLevel level,
      ServerPlayer player,
      EntropyBreathCone cone,
      double extraAccelerationRate,
      long gameTime) {
    int minChunkX = blockToChunk(cone.bounds().minX);
    int minChunkZ = blockToChunk(cone.bounds().minZ);
    int maxChunkX = blockToChunk(cone.bounds().maxX);
    int maxChunkZ = blockToChunk(cone.bounds().maxZ);
    int matchedTargets = 0;

    for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
      for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null) {
          continue;
        }

        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
          if (matchedTargets >= MAX_BLOCK_ENTITIES_PER_PLAYER) {
            return;
          }

          if (!(blockEntity instanceof AbstractFurnaceBlockEntity)
              && !(blockEntity instanceof BrewingStandBlockEntity)) {
            continue;
          }

          BlockPos pos = blockEntity.getBlockPos();
          if (blockEntity.isRemoved()
              || !cone.contains(Vec3.atCenterOf(pos))
              || !hasLineOfSight(level, player, cone, pos)) {
            continue;
          }

          if (blockEntity instanceof AbstractFurnaceBlockEntity) {
            accelerateFurnace(level, pos, extraAccelerationRate, gameTime);
            matchedTargets++;
          } else if (blockEntity instanceof BrewingStandBlockEntity) {
            accelerateBrewingStand(level, pos, extraAccelerationRate, gameTime);
            matchedTargets++;
          }
        }
      }
    }
  }

  private static void accelerateFurnace(
      ServerLevel level, BlockPos pos, double extraAccelerationRate, long gameTime) {
    TargetKey key = new TargetKey(level.dimension(), pos, TargetKind.FURNACE);
    int extraTicks = claimWholeTicks(key, extraAccelerationRate, gameTime, false);
    for (int i = 0; i < extraTicks; i++) {
      BlockEntity currentBlockEntity = level.getBlockEntity(pos);
      if (!(currentBlockEntity instanceof AbstractFurnaceBlockEntity currentFurnace)) {
        PROGRESS.remove(key);
        break;
      }
      AbstractFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), currentFurnace);
    }
  }

  private static void accelerateBrewingStand(
      ServerLevel level, BlockPos pos, double extraAccelerationRate, long gameTime) {
    TargetKey key = new TargetKey(level.dimension(), pos, TargetKind.BREWING);
    int extraTicks = claimWholeTicks(key, extraAccelerationRate, gameTime, false);
    for (int i = 0; i < extraTicks; i++) {
      BlockEntity currentBlockEntity = level.getBlockEntity(pos);
      if (!(currentBlockEntity instanceof BrewingStandBlockEntity currentBrewingStand)) {
        PROGRESS.remove(key);
        break;
      }
      BrewingStandBlockEntity.serverTick(level, pos, level.getBlockState(pos), currentBrewingStand);
    }
  }

  private static void accelerateCrops(
      ServerLevel level,
      ServerPlayer player,
      EntropyBreathCone cone,
      PlayerScan scan,
      double extraAccelerationRate,
      long gameTime) {
    int randomTickSpeed = level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING);
    // Vanilla makes randomTickSpeed selections from each 4096-position chunk section per tick.
    double expectedVanillaSelectionsPerBlock =
        randomTickSpeed <= 0 ? 0.0 : randomTickSpeed / 4096.0;
    double contribution = extraAccelerationRate * expectedVanillaSelectionsPerBlock;

    Iterator<BlockPos> iterator = scan.crops.keySet().iterator();
    while (iterator.hasNext()) {
      BlockPos pos = iterator.next();
      TargetKey key = new TargetKey(level.dimension(), pos, TargetKind.CROP);
      if (!isLoadedAndInside(level, cone, pos)
          || (shouldRecheckVisibility(pos, gameTime)
              && !hasLineOfSight(level, player, cone, pos))) {
        iterator.remove();
        PROGRESS.remove(key);
        continue;
      }

      BlockState state = level.getBlockState(pos);
      if (!state.is(ACCELERATED_CROPS) || !state.isRandomlyTicking()) {
        iterator.remove();
        PROGRESS.remove(key);
        continue;
      }

      int extraRandomTicks = claimWholeTicks(key, contribution, gameTime, true);
      for (int i = 0; i < extraRandomTicks; i++) {
        BlockState currentState = level.getBlockState(pos);
        if (!currentState.is(ACCELERATED_CROPS) || !currentState.isRandomlyTicking()) {
          iterator.remove();
          PROGRESS.remove(key);
          break;
        }
        currentState.randomTick(level, pos, level.random);
      }
    }
  }

  private static int claimWholeTicks(
      TargetKey key, double offeredContribution, long gameTime, boolean seedFraction) {
    if (offeredContribution <= 0.0 || !Double.isFinite(offeredContribution)) {
      return 0;
    }

    ProgressState state =
        PROGRESS.computeIfAbsent(
            key, ignored -> new ProgressState(seedFraction ? seededFraction(key) : 0.0));
    if (state.contributionTick != gameTime) {
      state.contributionTick = gameTime;
      state.maximumContributionThisTick = 0.0;
    }

    double additionalContribution =
        Math.max(0.0, offeredContribution - state.maximumContributionThisTick);
    state.maximumContributionThisTick =
        Math.max(state.maximumContributionThisTick, offeredContribution);
    state.fraction += additionalContribution;
    state.lastTouchedTick = gameTime;

    int wholeTicks = (int) Math.floor(state.fraction + 1.0E-9);
    state.fraction -= wholeTicks;
    return wholeTicks;
  }

  private static double seededFraction(TargetKey key) {
    long mixed = Integer.toUnsignedLong(key.hashCode() * 0x9E3779B9);
    return (mixed & 0xFFFFL) / 65536.0;
  }

  private static boolean isLoadedAndInside(
      ServerLevel level, EntropyBreathCone cone, BlockPos pos) {
    return getLoadedChunk(level, pos) != null && cone.contains(Vec3.atCenterOf(pos));
  }

  private static LevelChunk getLoadedChunk(ServerLevel level, BlockPos pos) {
    return level
        .getChunkSource()
        .getChunkNow(Math.floorDiv(pos.getX(), 16), Math.floorDiv(pos.getZ(), 16));
  }

  private static int blockToChunk(double coordinate) {
    return Math.floorDiv((int) Math.floor(coordinate), 16);
  }

  private static boolean hasLineOfSight(
      ServerLevel level, ServerPlayer player, EntropyBreathCone cone, BlockPos pos) {
    BlockHitResult hit =
        level.clip(
            new ClipContext(
                cone.origin(),
                Vec3.atCenterOf(pos),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player));
    return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
  }

  private static boolean shouldRecheckVisibility(BlockPos pos, long gameTime) {
    return Math.floorMod(gameTime + pos.asLong(), VISIBILITY_RECHECK_INTERVAL) == 0L;
  }

  private static void clearProgress(
      ResourceKey<Level> dimension, BlockPos pos, TargetKind targetKind) {
    PROGRESS.remove(new TargetKey(dimension, pos, targetKind));
  }

  private enum TargetKind {
    FURNACE,
    BREWING,
    CROP
  }

  private record TargetKey(ResourceKey<Level> dimension, BlockPos pos, TargetKind kind) {}

  private static final class ProgressState {
    private double fraction;
    private long contributionTick = Long.MIN_VALUE;
    private double maximumContributionThisTick;
    private long lastTouchedTick;

    private ProgressState(double fraction) {
      this.fraction = fraction;
    }
  }

  private static final class PlayerScan {
    private final ResourceKey<Level> dimension;
    private final Vec3 anchorOrigin;
    private final Vec3 anchorDirection;
    private final double anchorRange;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;
    private final Map<BlockPos, Long> crops = new HashMap<>();
    private int cursorX;
    private int cursorY;
    private int cursorZ;
    private long generation;

    private PlayerScan(ServerLevel level, EntropyBreathCone cone) {
      dimension = level.dimension();
      anchorOrigin = cone.origin();
      anchorDirection = cone.direction();
      anchorRange = cone.range();
      minX = (int) Math.floor(cone.bounds().minX);
      minY = Math.max(level.getMinBuildHeight(), (int) Math.floor(cone.bounds().minY));
      minZ = (int) Math.floor(cone.bounds().minZ);
      maxX = (int) Math.floor(cone.bounds().maxX);
      maxY = Math.min(level.getMaxBuildHeight() - 1, (int) Math.floor(cone.bounds().maxY));
      maxZ = (int) Math.floor(cone.bounds().maxZ);
      cursorX = minX;
      cursorY = minY;
      cursorZ = minZ;
    }

    private boolean needsReset(ServerLevel level, EntropyBreathCone cone) {
      return !dimension.equals(level.dimension())
          || anchorOrigin.distanceToSqr(cone.origin()) > MOVEMENT_INVALIDATION_DISTANCE_SQUARED
          || anchorDirection.dot(cone.direction()) < TURN_INVALIDATION_COSINE
          || Math.abs(anchorRange - cone.range()) > 0.25;
    }

    private int scanCrops(
        ServerLevel level, ServerPlayer player, EntropyBreathCone cone, int maximumPositions) {
      int consumed = 0;
      int cursorSteps = 0;
      int maximumCursorSteps = maximumPositions * MAX_SCAN_CURSOR_STEPS_MULTIPLIER;
      long startingGeneration = generation;
      while (consumed < maximumPositions
          && cursorSteps < maximumCursorSteps
          && generation == startingGeneration
          && minY <= maxY) {
        BlockPos pos = new BlockPos(cursorX, cursorY, cursorZ);
        long scannedGeneration = generation;
        advanceCursor();
        cursorSteps++;
        if (!cone.contains(Vec3.atCenterOf(pos)) || getLoadedChunk(level, pos) == null) {
          continue;
        }

        consumed++;
        BlockState state = level.getBlockState(pos);
        boolean isCrop = state.is(ACCELERATED_CROPS) && state.isRandomlyTicking();
        if (!isCrop || !hasLineOfSight(level, player, cone, pos)) {
          continue;
        }

        remember(crops, pos, MAX_CROPS_PER_PLAYER, scannedGeneration);
      }
      return consumed;
    }

    private void remember(
        Map<BlockPos, Long> targets, BlockPos pos, int maximumSize, long scannedGeneration) {
      if (targets.containsKey(pos) || targets.size() < maximumSize) {
        targets.put(pos.immutable(), scannedGeneration);
      }
    }

    private void advanceCursor() {
      cursorX++;
      if (cursorX <= maxX) {
        return;
      }
      cursorX = minX;
      cursorZ++;
      if (cursorZ <= maxZ) {
        return;
      }
      cursorZ = minZ;
      cursorY++;
      if (cursorY <= maxY) {
        return;
      }

      long completedGeneration = generation;
      crops.entrySet().removeIf(entry -> entry.getValue() < completedGeneration);
      generation++;
      cursorY = minY;
    }
  }
}
