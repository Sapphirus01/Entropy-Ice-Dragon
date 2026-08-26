package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler.EntropyRange;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Server-authoritative movement and rift effects for entropy rift leap. */
public final class EntropyRiftLeapService {
  private static final int MIN_SKILL_LEVEL = 1;
  private static final int MAX_SKILL_LEVEL = 4;
  private static final double BASE_DISTANCE = 16.0;
  private static final double DISTANCE_PER_LEVEL = 12.0;
  private static final double BASE_RADIUS = 2.0;
  private static final double RADIUS_PER_LEVEL = 1.0;
  private static final int BASE_TIME_STOP_TICKS = 60;
  private static final int TIME_STOP_TICKS_PER_LEVEL = 20;
  private static final double ENTROPY_COST = 1.0;
  private static final double FORCE_STRENGTH = 0.75;
  private static final double COLLISION_STEP = 0.25;
  private static final int MAX_COLLISION_STEPS = 1024;
  private static final double MIN_DIRECTION_LENGTH_SQR = 1.0E-12;
  private static final double PATH_QUERY_PADDING = 0.25;
  private static final double PATH_TARGET_INFLATION = 0.5;
  private static final DustParticleOptions START_DUST =
      new DustParticleOptions(new Vector3f(0.08F, 0.24F, 0.58F), 1.15F);
  private static final DustParticleOptions PATH_DUST =
      new DustParticleOptions(new Vector3f(0.38F, 0.28F, 0.92F), 0.8F);
  private static final DustParticleOptions END_DUST =
      new DustParticleOptions(new Vector3f(0.58F, 0.88F, 1.0F), 1.05F);

  private EntropyRiftLeapService() {}

  public static boolean cast(ServerPlayer player, int abilityAmplifier) {
    if (!isValidCaster(player)
        || abilityAmplifier < MIN_SKILL_LEVEL - 1
        || abilityAmplifier > MAX_SKILL_LEVEL - 1) {
      return false;
    }

    Vec3 direction = player.getLookAngle();
    if (!isFinite(direction) || direction.lengthSqr() <= MIN_DIRECTION_LENGTH_SQR) {
      return false;
    }
    direction = direction.normalize();

    int skillLevel = abilityAmplifier + 1;
    double maximumDistance = BASE_DISTANCE + DISTANCE_PER_LEVEL * skillLevel;
    double radius = BASE_RADIUS + RADIUS_PER_LEVEL * skillLevel;
    int timeStopTicks = BASE_TIME_STOP_TICKS + TIME_STOP_TICKS_PER_LEVEL * skillLevel;
    Vec3 origin = player.position();
    AABB originBounds = player.getBoundingBox();
    Vec3 aimedPosition = findAimedPosition(player, origin, direction, maximumDistance);
    Vec3 plannedDestination = findReachableDestination(player, origin, aimedPosition);
    if (plannedDestination == null) {
      return false;
    }

    if (origin.distanceToSqr(plannedDestination) > MIN_DIRECTION_LENGTH_SQR) {
      try {
        player.teleportTo(plannedDestination.x, plannedDestination.y, plannedDestination.z);
      } catch (RuntimeException ignored) {
        return false;
      }
    }
    Vec3 destination = player.position();
    if (!isFinite(destination)) {
      return false;
    }

    player.fallDistance = 0.0F;
    EntropyRange entropyRange = EntropyAttachmentHandler.classifyRange(player);
    EntropyAttachmentHandler.subtractEntropy(player, ENTROPY_COST);

    List<LivingEntity> pathTargets = findPathTargets(player, origin, destination, originBounds);
    for (LivingEntity target : pathTargets) {
      TimeStopService.apply(target, timeStopTicks, skillLevel, entropyRange);
    }

    applyRiftForces(player, origin, destination, radius);
    spawnParticles(player, origin, destination);
    playRiftSounds(player.serverLevel(), origin, destination);
    return true;
  }

  private static void playRiftSounds(ServerLevel level, Vec3 origin, Vec3 destination) {
    EIDSoundscapes.playRiftOpen(level, origin);
    EIDSoundscapes.playRiftClose(level, destination);
  }

  private static Vec3 findAimedPosition(
      ServerPlayer player, Vec3 origin, Vec3 direction, double maximumDistance) {
    Vec3 eyePosition = player.getEyePosition();
    Vec3 rayEnd = eyePosition.add(direction.scale(maximumDistance));
    HitResult blockHit =
        player
            .serverLevel()
            .clip(
                new ClipContext(
                    eyePosition,
                    rayEnd,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    player));
    Vec3 aimedPosition =
        blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : rayEnd;
    Vec3 displacement = aimedPosition.subtract(origin);
    double distance = displacement.length();
    if (!Double.isFinite(distance) || distance <= Math.sqrt(MIN_DIRECTION_LENGTH_SQR)) {
      return origin;
    }
    return distance <= maximumDistance
        ? aimedPosition
        : origin.add(displacement.scale(maximumDistance / distance));
  }

  private static Vec3 findReachableDestination(
      ServerPlayer player, Vec3 origin, Vec3 aimedPosition) {
    if (!isFinite(aimedPosition)) {
      return null;
    }

    Vec3 requestedMovement = aimedPosition.subtract(origin);
    double requestedDistance = requestedMovement.length();
    if (!Double.isFinite(requestedDistance)
        || requestedDistance <= Math.sqrt(MIN_DIRECTION_LENGTH_SQR)) {
      return isSafePlayerPosition(player, origin) ? origin : null;
    }

    if (!isSafePlayerPosition(player, origin)) {
      return null;
    }

    ServerLevel level = player.serverLevel();
    Vec3 currentPosition = origin;
    Vec3 lastSafePosition = origin;
    AABB currentBounds = player.getBoundingBox();
    // Resolve short segments so the floor can clip downward motion without cancelling horizontal
    // progress toward a lower point.
    for (int step = 0; step < MAX_COLLISION_STEPS; step++) {
      Vec3 remainingMovement = aimedPosition.subtract(currentPosition);
      double remainingDistance = remainingMovement.length();
      if (!Double.isFinite(remainingDistance)
          || remainingDistance <= Math.sqrt(MIN_DIRECTION_LENGTH_SQR)) {
        return lastSafePosition;
      }

      Vec3 requestedStep =
          remainingMovement.scale(Math.min(1.0, COLLISION_STEP / remainingDistance));
      Vec3 allowedStep =
          Entity.collideBoundingBox(player, requestedStep, currentBounds, level, List.of());
      if (!isFinite(allowedStep) || allowedStep.lengthSqr() <= MIN_DIRECTION_LENGTH_SQR) {
        break;
      }

      Vec3 candidate = currentPosition.add(allowedStep);
      if (!isSafePlayerPosition(player, candidate)) {
        break;
      }

      double previousDistanceSqr = currentPosition.distanceToSqr(aimedPosition);
      double candidateDistanceSqr = candidate.distanceToSqr(aimedPosition);
      if (!Double.isFinite(candidateDistanceSqr)
          || candidateDistanceSqr >= previousDistanceSqr - MIN_DIRECTION_LENGTH_SQR) {
        break;
      }

      currentPosition = candidate;
      lastSafePosition = candidate;
      currentBounds = currentBounds.move(allowedStep);
    }
    return lastSafePosition;
  }

  private static boolean isSafePlayerPosition(ServerPlayer player, Vec3 position) {
    if (!isFinite(position)) {
      return false;
    }

    ServerLevel level = player.serverLevel();
    AABB movedBounds = player.getBoundingBox().move(position.subtract(player.position()));
    BlockPos minimumCorner =
        BlockPos.containing(movedBounds.minX, movedBounds.minY, movedBounds.minZ);
    BlockPos maximumCorner =
        BlockPos.containing(movedBounds.maxX, movedBounds.maxY, movedBounds.maxZ);
    BlockPos minimumXMaximumZ =
        BlockPos.containing(movedBounds.minX, movedBounds.minY, movedBounds.maxZ);
    BlockPos maximumXMinimumZ =
        BlockPos.containing(movedBounds.maxX, movedBounds.minY, movedBounds.minZ);
    if (movedBounds.minY < level.getMinBuildHeight() + 1.0
        || movedBounds.maxY >= level.getMaxBuildHeight() - 1.0
        || !isChunkLoaded(level, minimumCorner)
        || !isChunkLoaded(level, maximumCorner)
        || !isChunkLoaded(level, minimumXMaximumZ)
        || !isChunkLoaded(level, maximumXMinimumZ)
        || !level.getWorldBorder().isWithinBounds(movedBounds)) {
      return false;
    }
    return level.noCollision(player, movedBounds);
  }

  private static List<LivingEntity> findPathTargets(
      ServerPlayer player, Vec3 origin, Vec3 destination, AABB originBounds) {
    Vec3 displacement = destination.subtract(origin);
    AABB queryBounds =
        originBounds
            .expandTowards(displacement)
            .inflate(PATH_QUERY_PADDING + PATH_TARGET_INFLATION);
    double halfWidth = Math.max(PATH_QUERY_PADDING, player.getBbWidth() * 0.5);
    double halfHeight = Math.max(PATH_QUERY_PADDING, player.getBbHeight() * 0.5);
    Vec3 pathStart = origin.add(0.0, halfHeight, 0.0);
    Vec3 pathEnd = destination.add(0.0, halfHeight, 0.0);

    return player
        .serverLevel()
        .getEntitiesOfClass(
            LivingEntity.class,
            queryBounds,
            target ->
                isValidTarget(player, target)
                    && target
                        .getBoundingBox()
                        .inflate(
                            halfWidth + PATH_TARGET_INFLATION,
                            halfHeight + PATH_TARGET_INFLATION,
                            halfWidth + PATH_TARGET_INFLATION)
                        .clip(pathStart, pathEnd)
                        .isPresent());
  }

  private static void applyRiftForces(
      ServerPlayer player, Vec3 origin, Vec3 destination, double radius) {
    ServerLevel level = player.serverLevel();
    double centerOffset = player.getBbHeight() * 0.5;
    Vec3 startCenter = origin.add(0.0, centerOffset, 0.0);
    Vec3 endCenter = destination.add(0.0, centerOffset, 0.0);
    AABB bounds = new AABB(startCenter, endCenter).inflate(radius);
    double radiusSqr = radius * radius;

    for (Entity target :
        level.getEntities(player, bounds, target -> isValidRiftForceTarget(player, target))) {
      Vec3 targetCenter = target.getBoundingBox().getCenter();
      double startDistanceSqr = startCenter.distanceToSqr(targetCenter);
      double endDistanceSqr = endCenter.distanceToSqr(targetCenter);
      boolean withinStartRift = startDistanceSqr <= radiusSqr;
      boolean withinEndRift = endDistanceSqr <= radiusSqr;
      if (!withinStartRift && !withinEndRift) {
        continue;
      }

      // A short leap can make both rift radii overlap. Assign an entity to its nearest rift so the
      // pull and push cannot cancel each other in the same server tick.
      boolean pulling = withinStartRift && (!withinEndRift || startDistanceSqr <= endDistanceSqr);
      Vec3 center = pulling ? startCenter : endCenter;
      Vec3 force = pulling ? center.subtract(targetCenter) : targetCenter.subtract(center);
      if (!isFinite(force) || force.lengthSqr() <= MIN_DIRECTION_LENGTH_SQR) {
        if (pulling) {
          continue;
        }
        force = player.getLookAngle();
      }
      if (!isFinite(force) || force.lengthSqr() <= MIN_DIRECTION_LENGTH_SQR) {
        continue;
      }
      force = force.normalize().scale(FORCE_STRENGTH);

      // Apply one collision-aware displacement immediately. This keeps the effect observable even
      // when Mob AI or the path time stop clears velocity before the next movement tick.
      target.move(MoverType.SELF, force);
      target.push(force.x, force.y, force.z);
      target.hurtMarked = true;
    }
  }

  private static void spawnParticles(ServerPlayer player, Vec3 origin, Vec3 destination) {
    ServerLevel level = player.serverLevel();
    double centerOffset = Math.max(0.5, player.getBbHeight() * 0.5);
    double rangeMultiplier = DragonVisualScale.particleRangeMultiplier(player);
    Vec3 startCenter = origin.add(0.0, centerOffset, 0.0);
    Vec3 endCenter = destination.add(0.0, centerOffset, 0.0);
    spawnRiftShell(player, startCenter, 1.15 * rangeMultiplier, START_DUST, true);
    spawnPath(player, startCenter, endCenter);
    spawnRiftShell(player, endCenter, 1.4 * rangeMultiplier, END_DUST, false);
  }

  private static void spawnRiftShell(
      ServerPlayer player,
      Vec3 center,
      double radius,
      DustParticleOptions dust,
      boolean collapsing) {
    ServerLevel level = player.serverLevel();
    int rings = 5;
    int pointsPerRing = DragonVisualScale.particleCount(player, 12);
    for (int ring = 0; ring < rings; ring++) {
      double latitude = -Math.PI * 0.5 + Math.PI * (ring + 0.5) / rings;
      double horizontalRadius = Math.cos(latitude) * radius;
      double y = center.y + Math.sin(latitude) * radius;
      for (int point = 0; point < pointsPerRing; point++) {
        double angle = Math.PI * 2.0 * point / pointsPerRing + ring * 0.37;
        double x = center.x + Math.cos(angle) * horizontalRadius;
        double z = center.z + Math.sin(angle) * horizontalRadius;
        level.sendParticles(dust, x, y, z, 1, 0.01, 0.01, 0.01, 0.0);
      }
    }

    level.sendParticles(
        collapsing ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.SNOWFLAKE,
        center.x,
        center.y,
        center.z,
        DragonVisualScale.particleCount(player, 24),
        radius * 0.75,
        radius * 0.75,
        radius * 0.75,
        0.04);
    level.sendParticles(
        ParticleTypes.CLOUD,
        center.x,
        center.y,
        center.z,
        DragonVisualScale.particleCount(player, 10),
        radius * 0.45,
        radius * 0.35,
        radius * 0.45,
        0.01);
  }

  private static void spawnPath(ServerPlayer player, Vec3 start, Vec3 end) {
    ServerLevel level = player.serverLevel();
    double distance = start.distanceTo(end);
    int segments =
        Math.clamp(
            (int) Math.ceil(distance * 1.5 * DragonVisualScale.particleDensityMultiplier(player)),
            4,
            96);
    for (int index = 0; index <= segments; index++) {
      double progress = (double) index / segments;
      Vec3 position = start.lerp(end, progress);
      level.sendParticles(PATH_DUST, position.x, position.y, position.z, 1, 0.04, 0.04, 0.04, 0.0);
      if (index % 3 == 0) {
        level.sendParticles(
            ParticleTypes.REVERSE_PORTAL,
            position.x,
            position.y,
            position.z,
            1,
            0.03,
            0.03,
            0.03,
            0.01);
      }
    }
  }

  private static boolean isValidCaster(ServerPlayer player) {
    return player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && !ExileService.isExiled(player)
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  private static boolean isValidTarget(ServerPlayer player, LivingEntity target) {
    return target != player
        && target.level() == player.level()
        && target.isAlive()
        && !target.isRemoved()
        && !target.isSpectator()
        && !ExileService.isExiled(target);
  }

  private static boolean isValidRiftForceTarget(ServerPlayer player, Entity target) {
    return target != player
        && target.level() == player.level()
        && target.isAlive()
        && !target.isRemoved()
        && !target.isSpectator()
        && (!(target instanceof LivingEntity living) || !ExileService.isExiled(living));
  }

  private static boolean isChunkLoaded(ServerLevel level, BlockPos position) {
    return level.hasChunk(
        SectionPos.blockToSectionCoord(position.getX()),
        SectionPos.blockToSectionCoord(position.getZ()));
  }

  private static boolean isFinite(Vec3 vector) {
    return vector != null
        && Double.isFinite(vector.x)
        && Double.isFinite(vector.y)
        && Double.isFinite(vector.z);
  }
}
