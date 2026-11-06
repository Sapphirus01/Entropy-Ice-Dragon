package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyIceTimelineState;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyIceTimelineState.Phase;
import by.sapphirus.entropy_ice_dragon.attachment.TimelineProjectionState;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingMirrorImageItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload;
import by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload.Branch;
import by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload.Kind;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Server-authoritative cast, projection, damage, persistence, and escape state machine. */
@Slf4j
public final class EntropyIceTimelineService {
  public static final double HIGH_ENTROPY_THRESHOLD = 15.0;
  public static final int HIGH_ENTROPY_DURATION_TICKS = 2_400;
  public static final int INFINITE_DURATION = -1;
  public static final double ENTROPY_GAIN = 4.0;
  public static final int MAX_PROJECTIONS = EntropyIceTimelineState.MAX_PROJECTIONS;

  private static final double ADULT_GROWTH = 40.0;
  private static final double SAFE_SEARCH_RADIUS = 3.0;
  private static final double PROJECTION_VISUAL_VERTICAL_OFFSET = -0.6;
  private static final double MINIMUM_OWNER_SEPARATION = 2.25;
  private static final double MAXIMUM_PROJECTION_SPACING_SCALE = 2.25;
  private static final double REFERENCE_PROJECTION_SPACING_SCALE =
      Math.sqrt(DragonVisualScale.SCALE_AT_GROWTH_120);
  private static final DustParticleOptions LOW_DUST =
      new DustParticleOptions(new Vector3f(0.38F, 0.78F, 1.0F), 0.9F);
  private static final DustParticleOptions HIGH_DUST =
      new DustParticleOptions(new Vector3f(0.42F, 0.28F, 0.92F), 0.9F);
  private static final Set<UUID> REPLACING_CONTROL = ConcurrentHashMap.newKeySet();
  private static final Set<UUID> SUPPRESSING_REMOVAL = ConcurrentHashMap.newKeySet();
  private static final Map<UUID, Long> ESCAPE_COMMIT_GAME_TIME = new ConcurrentHashMap<>();

  private EntropyIceTimelineService() {}

  /** Commits a completed Dragon Survival cast without delegating resource changes to callbacks. */
  public static boolean cast(ServerPlayer player) {
    if (!isValidCaster(player)) {
      return false;
    }

    reconcileAvailablePlayer(player);
    EntropyIceTimelineState currentState = existingState(player);
    if (EntropyIceTimelineState.isValid(currentState) && currentState.phase() == Phase.ESCAPING) {
      return false;
    }

    int consumedStacks = EntropyIceStackService.getStacks(player);
    double entropy = EntropyAttachmentHandler.getEntropy(player);
    boolean highEntropy = entropy >= HIGH_ENTROPY_THRESHOLD;
    int projectionCount = calculateProjectionCount(consumedStacks, highEntropy);
    List<TimelineProjectionState> projections = createInitialProjections(player, projectionCount);
    EntropyIceTimelineState candidate =
        EntropyIceTimelineState.active(highEntropy, consumedStacks, projections);
    if (!EntropyIceTimelineState.isValid(candidate)) {
      return false;
    }

    MobEffectInstance previousControl = copyEffect(player.getEffect(EIDEffects.TIMELINE_EFFECT));
    EntropyIceTimelineState previousState = currentState;
    List<Branch> replacedVisuals = visualBranches(player, currentState);
    MobEffectInstance control =
        new MobEffectInstance(
            EIDEffects.TIMELINE_EFFECT,
            highEntropy ? HIGH_ENTROPY_DURATION_TICKS : INFINITE_DURATION,
            0,
            false,
            true,
            true);

    UUID playerId = player.getUUID();
    REPLACING_CONTROL.add(playerId);
    try {
      storeState(player, candidate);
      player.forceAddEffect(control, null);
      if (player.getEffect(EIDEffects.TIMELINE_EFFECT) != control) {
        restorePreviousControl(player, previousControl, previousState);
        return false;
      }
    } catch (RuntimeException exception) {
      restorePreviousControl(player, previousControl, previousState);
      return false;
    } finally {
      REPLACING_CONTROL.remove(playerId);
    }

    // The complete control and attachment are installed before addon-owned resources are paid.
    try {
      EntropyIceStackService.clearStacks(player);
      if (EntropyIceStackService.getStacks(player) != 0) {
        rollbackCast(player, consumedStacks, entropy, previousControl, previousState);
        return false;
      }
      EntropyAttachmentHandler.addEntropy(player, ENTROPY_GAIN);
      OrbitingMirrorImageItemDisplayManager.getInstance().reconcile(player, candidate);
      spawnCastParticles(player, candidate);
      EIDSoundscapes.playTimelineFreeze(player.serverLevel(), player.position(), highEntropy);
      clearLegacyAttachment(player);
      if (!replacedVisuals.isEmpty()) {
        EntropyDefenseVisualPayload.timeline(
            player, Kind.TIMELINE_REPLACE, previousState.highEntropy(), -1, replacedVisuals);
      }
      EntropyDefenseVisualPayload.timeline(player, Kind.TIMELINE_START, highEntropy, -1, List.of());
      return true;
    } catch (RuntimeException exception) {
      rollbackCast(player, consumedStacks, entropy, previousControl, previousState);
      return false;
    }
  }

  /** Advances persisted motion and publishes the same positions through tracked entities. */
  public static boolean tick(ServerPlayer player) {
    MobEffectInstance control = player.getEffect(EIDEffects.TIMELINE_EFFECT);
    if (control == null) {
      return false;
    }
    EntropyIceTimelineState state = ensureActiveState(player, control);
    if (!EntropyIceTimelineState.isValid(state) || state.phase() == Phase.ESCAPING) {
      return false;
    }

    List<TimelineProjectionState> moved = new ArrayList<>(state.remainingProjectionCount());
    for (TimelineProjectionState projection : state.projections()) {
      moved.add(advanceProjection(player, projection));
    }
    EntropyIceTimelineState advanced = state.withProjections(moved);
    if (!EntropyIceTimelineState.isValid(advanced)) {
      return false;
    }
    storeState(player, advanced);
    if (ExileService.isExiled(player)) {
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    } else {
      OrbitingMirrorImageItemDisplayManager.getInstance().reconcile(player, advanced);
    }
    return true;
  }

  public static void onControlEffectStarted(ServerPlayer player) {
    if (!REPLACING_CONTROL.contains(player.getUUID())) {
      reconcileAvailablePlayer(player);
    }
  }

  /** Handles both the post-escape immunity and eligible entity-attributed projection selection. */
  public static boolean shouldCancelIncomingDamage(ServerPlayer player, DamageSource source) {
    if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || isAvatarSettlement(source)) {
      return false;
    }

    EntropyIceTimelineState state = existingState(player);
    if (EntropyIceTimelineState.isValid(state)
        && state.phase() == Phase.ESCAPING
        && state.remainingInvulnerabilityTicks() > 0) {
      return true;
    }
    if (!isActiveWithControl(player, state) || !hasAttributedAttacker(source)) {
      return false;
    }

    int selectedProjection = player.getRandom().nextInt(state.remainingProjectionCount());
    if (!breakProjection(player, state, selectedProjection)) {
      log.warn("Could not consume an entropy ice timeline projection for {}", player.getUUID());
    }
    return true;
  }

  /** Runs at LivingDamageEvent.Pre LOWEST, after project-owned damage reductions. */
  public static boolean tryEscapeLethalDamage(
      ServerPlayer player, DamageSource source, float pendingDamage) {
    if (!(pendingDamage > 0.0F)
        || !Float.isFinite(pendingDamage)
        || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
        || isAvatarSettlement(source)
        || player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
      return false;
    }

    EntropyIceTimelineState state = existingState(player);
    if (!isActiveWithControl(player, state)
        || pendingDamage < player.getHealth() + player.getAbsorptionAmount()) {
      return false;
    }

    EscapeDestination selected = chooseSafeLiveProjection(player, state);
    if (selected == null) {
      return false;
    }
    Vec3 destination = selected.position();
    List<Branch> escapedVisuals = visualBranches(player, state);

    EntropyIceTimelineState pending = state.withPhase(Phase.ESCAPE_PENDING);
    EntropyIceTimelineState escaping =
        EntropyIceTimelineState.escaping(
            state, EntropyIceTimelineState.ESCAPE_INVULNERABILITY_TICKS);
    if (!EntropyIceTimelineState.isValid(pending) || !EntropyIceTimelineState.isValid(escaping)) {
      return false;
    }
    MobEffectInstance previousControl = copyEffect(player.getEffect(EIDEffects.TIMELINE_EFFECT));
    if (previousControl == null) {
      return false;
    }

    Vec3 origin = player.position();
    float previousFallDistance = player.fallDistance;
    storeState(player, pending);
    if (!removeControlForTerminalTransition(player)) {
      storeState(player, state);
      return false;
    }

    try {
      player.teleportTo(destination.x, destination.y, destination.z);
      player.fallDistance = 0.0F;
      storeState(player, escaping);
      ESCAPE_COMMIT_GAME_TIME.put(player.getUUID(), player.serverLevel().getGameTime());
    } catch (RuntimeException exception) {
      rollbackEscape(player, origin, previousFallDistance, previousControl, state);
      return false;
    }

    EntropyDefenseVisualPayload.timeline(
        player, Kind.TIMELINE_ESCAPE, state.highEntropy(), selected.index(), escapedVisuals);

    OrbitingMirrorImageItemDisplayManager displayManager =
        OrbitingMirrorImageItemDisplayManager.getInstance();
    try {
      for (TimelineProjectionState projection : state.projections()) {
        Vec3 projectionPosition =
            displayManager.getProjectionPosition(player, projection.projectionIndex());
        spawnProjectionBreak(
            player.serverLevel(),
            projectionPosition == null
                ? origin.add(projection.relativePosition())
                : projectionPosition,
            state.highEntropy());
      }
    } catch (RuntimeException exception) {
      log.warn(
          "Could not finish entropy ice timeline escape particles for {}",
          player.getUUID(),
          exception);
    } finally {
      try {
        displayManager.destroyAllForPlayer(player.getUUID());
      } catch (RuntimeException exception) {
        log.warn(
            "Could not finish entropy ice timeline escape display cleanup for {}",
            player.getUUID(),
            exception);
      }
    }
    try {
      spawnEscapePath(player.serverLevel(), origin, destination, state.highEntropy());
    } catch (RuntimeException exception) {
      log.warn(
          "Could not finish entropy ice timeline escape path for {}", player.getUUID(), exception);
    }
    return true;
  }

  /** Marks a pre-mutation removal and lets player post-tick confirm cancellation or completion. */
  public static void onRemovalScheduled(ServerPlayer player, MobEffectInstance removedEffect) {
    if (SUPPRESSING_REMOVAL.contains(player.getUUID())
        || REPLACING_CONTROL.contains(player.getUUID())
        || removedEffect == null
        || !removedEffect.is(EIDEffects.TIMELINE_EFFECT)) {
      return;
    }
    EntropyIceTimelineState state = existingState(player);
    if (EntropyIceTimelineState.isValid(state)
        && state.phase() != Phase.ESCAPING
        && state.phase() != Phase.CLEANUP_PENDING) {
      storeState(player, state.withPhase(Phase.CLEANUP_PENDING));
    }
  }

  /** Confirms effect removal and advances a persistent post-escape immunity across reconnects. */
  public static void onPlayerPostTick(ServerPlayer player) {
    EntropyIceTimelineState state = existingState(player);
    if (!EntropyIceTimelineState.isValid(state)) {
      if (player.hasEffect(EIDEffects.TIMELINE_EFFECT)) {
        reconcileAvailablePlayer(player);
      } else {
        clearState(player);
        clearLegacyAttachment(player);
      }
      return;
    }

    if (state.phase() == Phase.ESCAPING) {
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
      if (player.hasEffect(EIDEffects.TIMELINE_EFFECT)) {
        removeControlForTerminalTransition(player);
      }
      Long commitGameTime = ESCAPE_COMMIT_GAME_TIME.remove(player.getUUID());
      if (commitGameTime != null && commitGameTime == player.serverLevel().getGameTime()) {
        return;
      }
      if (state.remainingInvulnerabilityTicks() <= 1) {
        clearState(player);
      } else {
        storeState(
            player,
            state.withRemainingInvulnerabilityTicks(state.remainingInvulnerabilityTicks() - 1));
      }
      return;
    }

    if (player.hasEffect(EIDEffects.TIMELINE_EFFECT)) {
      if (state.phase() == Phase.CLEANUP_PENDING || state.phase() == Phase.ESCAPE_PENDING) {
        state = state.withPhase(Phase.ACTIVE);
        storeState(player, state);
      }
      reconcileDisplays(player);
    } else {
      if (state.phase() == Phase.CLEANUP_PENDING && player.isAlive()) {
        EntropyDefenseVisualPayload.timeline(
            player, Kind.TIMELINE_END, state.highEntropy(), -1, visualBranches(player, state));
      }
      clearState(player);
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    }
  }

  /** Reconciles persisted state, 0.18.5 legacy data, effect-only saves, and visual entities. */
  public static void reconcileAvailablePlayer(ServerPlayer player) {
    EntropyIceTimelineState state = existingState(player);
    boolean hasControl = player.hasEffect(EIDEffects.TIMELINE_EFFECT);
    if (state != null && !EntropyIceTimelineState.isValid(state)) {
      player.removeData(EIDAttachments.ENTROPY_ICE_TIMELINE_STATE);
      state = null;
    }

    if (EntropyIceTimelineState.isValid(state) && state.phase() == Phase.ESCAPING) {
      if (hasControl) {
        removeControlForTerminalTransition(player);
      }
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
      clearLegacyAttachment(player);
      return;
    }

    if (!hasControl) {
      clearState(player);
      clearLegacyAttachment(player);
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
      return;
    }

    if (!EntropyIceTimelineState.isValid(state)) {
      Integer legacyStacks =
          player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER);
      state =
          createLegacyState(
              player,
              legacyStacks == null ? 0 : EntropyIceStackService.clampStacks(legacyStacks),
              player.getEffect(EIDEffects.TIMELINE_EFFECT));
      if (!EntropyIceTimelineState.isValid(state)) {
        removeControlForTerminalTransition(player);
        clearState(player);
        return;
      }
      storeState(player, state);
    } else if (state.phase() == Phase.CLEANUP_PENDING || state.phase() == Phase.ESCAPE_PENDING) {
      state = state.withPhase(Phase.ACTIVE);
      storeState(player, state);
    }

    clearLegacyAttachment(player);
    reconcileDisplays(player);
  }

  public static void reconcileDisplays(ServerPlayer player) {
    EntropyIceTimelineState state = existingState(player);
    if (!isActiveWithControl(player, state) || ExileService.isExiled(player)) {
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
      return;
    }
    OrbitingMirrorImageItemDisplayManager.getInstance().reconcile(player, state);
  }

  public static EntropyIceTimelineState snapshotState(ServerPlayer player) {
    reconcileAvailablePlayer(player);
    EntropyIceTimelineState state = existingState(player);
    return EntropyIceTimelineState.isValid(state) ? state : EntropyIceTimelineState.EMPTY;
  }

  /** Exactly replaces an active timeline without invoking normal cast resource mutations. */
  public static boolean restoreControlEffect(
      ServerPlayer player, MobEffectInstance savedEffect, EntropyIceTimelineState savedState) {
    if (savedEffect == null
        || !savedEffect.is(EIDEffects.TIMELINE_EFFECT)
        || !EntropyIceTimelineState.isValid(savedState)
        || savedState.phase() == Phase.ESCAPING) {
      return false;
    }

    EntropyIceTimelineState restoredState = relocateSavedProjections(player, savedState);
    if (!EntropyIceTimelineState.isValid(restoredState)) {
      return false;
    }

    EntropyIceTimelineState previousState = existingState(player);
    MobEffectInstance previousControl = copyEffect(player.getEffect(EIDEffects.TIMELINE_EFFECT));
    MobEffectInstance restoredControl = new MobEffectInstance(savedEffect);
    UUID playerId = player.getUUID();
    REPLACING_CONTROL.add(playerId);
    try {
      storeState(player, restoredState);
      player.forceAddEffect(restoredControl, null);
      if (player.getEffect(EIDEffects.TIMELINE_EFFECT) != restoredControl) {
        restorePreviousControl(player, previousControl, previousState);
        return false;
      }
      clearLegacyAttachment(player);
    } catch (RuntimeException exception) {
      restorePreviousControl(player, previousControl, previousState);
      return false;
    } finally {
      REPLACING_CONTROL.remove(playerId);
    }

    try {
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(playerId);
      OrbitingMirrorImageItemDisplayManager.getInstance().reconcile(player, restoredState);
    } catch (RuntimeException exception) {
      log.warn("Timeline visuals will retry after restore for {}", playerId, exception);
    }
    return true;
  }

  /** Restores only an archived escape immunity; it never teleports or recreates projections. */
  public static boolean restoreEscapingState(
      ServerPlayer player, EntropyIceTimelineState savedState) {
    if (!EntropyIceTimelineState.isValid(savedState) || savedState.phase() != Phase.ESCAPING) {
      return false;
    }
    if (player.hasEffect(EIDEffects.TIMELINE_EFFECT)
        && !removeControlForTerminalTransition(player)) {
      return false;
    }
    storeState(player, savedState);
    clearLegacyAttachment(player);
    ESCAPE_COMMIT_GAME_TIME.put(player.getUUID(), player.serverLevel().getGameTime());
    try {
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    } catch (RuntimeException exception) {
      log.warn("Timeline escape visuals will retry cleanup for {}", player.getUUID(), exception);
    }
    return true;
  }

  /** Builds the deterministic low-entropy fallback available to a 0.18.5 reverse-scale snapshot. */
  public static EntropyIceTimelineState legacySnapshotState(
      ServerPlayer player, MobEffectInstance savedEffect, int storedStacks) {
    if (savedEffect == null || !savedEffect.is(EIDEffects.TIMELINE_EFFECT)) {
      return EntropyIceTimelineState.EMPTY;
    }
    return createLegacyState(player, EntropyIceStackService.clampStacks(storedStacks), savedEffect);
  }

  public static void onPlayerLogout(ServerPlayer player) {
    UUID playerId = player.getUUID();
    REPLACING_CONTROL.remove(playerId);
    SUPPRESSING_REMOVAL.remove(playerId);
    ESCAPE_COMMIT_GAME_TIME.remove(playerId);
    OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(playerId);
  }

  public static void onPlayerDeath(ServerPlayer player) {
    abandon(player);
  }

  /** Species changes discard active projections and any remaining escape immunity. */
  public static void clearForSpeciesChange(ServerPlayer player) {
    abandon(player);
  }

  public static void clearDeathClone(ServerPlayer original, ServerPlayer clone) {
    abandon(original);
    abandon(clone);
  }

  public static EntropyIceTimelineState state(ServerPlayer player) {
    EntropyIceTimelineState state = existingState(player);
    return EntropyIceTimelineState.isValid(state) ? state : EntropyIceTimelineState.EMPTY;
  }

  /** Projection count excludes the real body and is defensively capped only for corrupt data. */
  public static int calculateProjectionCount(int consumedStacks) {
    return calculateProjectionCount(consumedStacks, false);
  }

  public static int calculateProjectionCount(int consumedStacks, boolean highEntropy) {
    long normalizedStacks = EntropyIceStackService.clampStacks(consumedStacks);
    long baseProjectionCount = 4L + normalizedStacks;
    long projectionCount = highEntropy ? baseProjectionCount * 3L / 2L : baseProjectionCount;
    return (int) Math.min(projectionCount, (long) MAX_PROJECTIONS);
  }

  private static boolean breakProjection(
      ServerPlayer player, EntropyIceTimelineState state, int projectionOrdinal) {
    List<TimelineProjectionState> projections = state.projections();
    if (projectionOrdinal < 0 || projectionOrdinal >= projections.size()) {
      return false;
    }
    TimelineProjectionState selected = projections.get(projectionOrdinal);
    List<Branch> consumedVisual = List.of(visualBranch(player, selected));

    if (projections.size() == 1) {
      OrbitingMirrorImageItemDisplayManager displayManager =
          OrbitingMirrorImageItemDisplayManager.getInstance();
      Vec3 position = displayManager.getProjectionPosition(player, selected.projectionIndex());
      if (!removeControlForTerminalTransition(player)) {
        return false;
      }
      clearState(player);
      EntropyDefenseVisualPayload.timeline(
          player,
          Kind.TIMELINE_CONSUME,
          state.highEntropy(),
          selected.projectionIndex(),
          consumedVisual);
      try {
        displayManager.destroyAllForPlayer(player.getUUID());
        spawnProjectionBreak(
            player.serverLevel(),
            position == null ? player.position().add(selected.relativePosition()) : position,
            state.highEntropy());
      } catch (RuntimeException exception) {
        log.warn(
            "Timeline projection visuals will retry cleanup for {}", player.getUUID(), exception);
      }
      return true;
    }

    List<TimelineProjectionState> remaining = new ArrayList<>(projections);
    remaining.remove(projectionOrdinal);
    EntropyIceTimelineState updated = state.withProjections(remaining);
    if (!EntropyIceTimelineState.isValid(updated)) {
      return false;
    }
    OrbitingMirrorImageItemDisplayManager displayManager =
        OrbitingMirrorImageItemDisplayManager.getInstance();
    Vec3 position = displayManager.getProjectionPosition(player, selected.projectionIndex());
    storeState(player, updated);
    EntropyDefenseVisualPayload.timeline(
        player,
        Kind.TIMELINE_CONSUME,
        state.highEntropy(),
        selected.projectionIndex(),
        consumedVisual);
    try {
      displayManager.destroyProjection(player, selected.projectionIndex());
      displayManager.reconcile(player, updated);
      spawnProjectionBreak(
          player.serverLevel(),
          position == null ? player.position().add(selected.relativePosition()) : position,
          state.highEntropy());
    } catch (RuntimeException exception) {
      log.warn(
          "Timeline projection visuals will retry reconciliation for {}",
          player.getUUID(),
          exception);
    }
    return true;
  }

  private static EscapeDestination chooseSafeLiveProjection(
      ServerPlayer player, EntropyIceTimelineState state) {
    List<TimelineProjectionState> projections = state.projections();
    if (projections.isEmpty()) {
      return null;
    }
    int start = player.getRandom().nextInt(projections.size());
    OrbitingMirrorImageItemDisplayManager manager =
        OrbitingMirrorImageItemDisplayManager.getInstance();
    for (int offset = 0; offset < projections.size(); offset++) {
      TimelineProjectionState projection = projections.get((start + offset) % projections.size());
      Vec3 entityPosition = manager.getProjectionPosition(player, projection.projectionIndex());
      if (entityPosition != null && isSafeEscapePosition(player, entityPosition)) {
        return new EscapeDestination(projection.projectionIndex(), entityPosition);
      }
    }
    return null;
  }

  private record EscapeDestination(int index, Vec3 position) {}

  private static List<Branch> visualBranches(ServerPlayer player, EntropyIceTimelineState state) {
    if (!EntropyIceTimelineState.isValid(state) || state.phase() == Phase.ESCAPING) {
      return List.of();
    }
    return state.projections().stream()
        .map(projection -> visualBranch(player, projection))
        .toList();
  }

  private static Branch visualBranch(ServerPlayer player, TimelineProjectionState projection) {
    Vec3 point =
        OrbitingMirrorImageItemDisplayManager.getInstance()
            .getProjectionPosition(player, projection.projectionIndex());
    return new Branch(
        projection.projectionIndex(),
        point == null ? player.position().add(projection.relativePosition()) : point,
        player.getYRot());
  }

  private static List<TimelineProjectionState> createInitialProjections(
      ServerPlayer player, int projectionCount) {
    long baseSeed =
        player.getUUID().getMostSignificantBits()
            ^ player.getUUID().getLeastSignificantBits()
            ^ player.serverLevel().getGameTime();
    return createInitialProjections(player, projectionCount, baseSeed);
  }

  private static List<TimelineProjectionState> createInitialProjections(
      ServerPlayer player, int projectionCount, long baseSeed) {
    List<TimelineProjectionState> projections = new ArrayList<>(projectionCount);
    for (int index = 0; index < projectionCount; index++) {
      long visualSeed = mixSeed(baseSeed, index);
      int phaseTicks = index % TimelineProjectionState.MAX_MOTION_PHASE_TICKS;
      Vec3 desiredRelative = projectionRelativePosition(player, visualSeed, phaseTicks);
      Vec3 safePosition =
          findSafeProjectionPosition(
              player, player.position().add(desiredRelative), index, baseSeed + index);
      if (safePosition == null) {
        return List.of();
      }
      projections.add(
          TimelineProjectionState.create(
              index,
              safePosition.subtract(player.position()),
              TimelineProjectionState.orbitVelocity(visualSeed, phaseTicks),
              phaseTicks,
              visualSeed));
    }
    return List.copyOf(projections);
  }

  private static TimelineProjectionState advanceProjection(
      ServerPlayer player, TimelineProjectionState projection) {
    int phaseTicks =
        (projection.motionPhaseTicks() + 1) % TimelineProjectionState.MAX_MOTION_PHASE_TICKS;
    Vec3 desiredRelative = projectionRelativePosition(player, projection.visualSeed(), phaseTicks);
    Vec3 safe =
        findSafeProjectionPosition(
            player,
            player.position().add(desiredRelative),
            projection.projectionIndex(),
            projection.visualSeed());
    if (safe == null) {
      safe = player.position().add(projection.relativePosition());
    }
    return projection.withMotion(
        safe.subtract(player.position()),
        TimelineProjectionState.orbitVelocity(projection.visualSeed(), phaseTicks),
        phaseTicks);
  }

  private static EntropyIceTimelineState relocateSavedProjections(
      ServerPlayer player, EntropyIceTimelineState savedState) {
    List<TimelineProjectionState> relocated =
        new ArrayList<>(savedState.remainingProjectionCount());
    for (TimelineProjectionState projection : savedState.projections()) {
      Vec3 desiredRelative =
          projectionRelativePosition(
              player, projection.visualSeed(), projection.motionPhaseTicks());
      Vec3 safe =
          findSafeProjectionPosition(
              player,
              player.position().add(desiredRelative),
              projection.projectionIndex(),
              projection.visualSeed());
      if (safe == null) {
        return EntropyIceTimelineState.EMPTY;
      }
      relocated.add(
          projection.withMotion(
              safe.subtract(player.position()),
              TimelineProjectionState.orbitVelocity(
                  projection.visualSeed(), projection.motionPhaseTicks()),
              projection.motionPhaseTicks()));
    }
    return EntropyIceTimelineState.restored(
        savedState.entropyBand(),
        savedState.consumedStacks(),
        savedState.initialProjectionCount(),
        savedState.remainingProjectionCount(),
        savedState.phase(),
        savedState.remainingInvulnerabilityTicks(),
        relocated);
  }

  private static EntropyIceTimelineState createLegacyState(
      ServerPlayer player, int storedStacks, MobEffectInstance control) {
    if (control == null || !control.is(EIDEffects.TIMELINE_EFFECT)) {
      return EntropyIceTimelineState.EMPTY;
    }
    int projectionCount = calculateProjectionCount(storedStacks);
    long legacySeed =
        player.getUUID().getMostSignificantBits()
            ^ Long.rotateLeft(player.getUUID().getLeastSignificantBits(), 17)
            ^ ((long) storedStacks << 32)
            ^ control.getDuration();
    List<TimelineProjectionState> projections =
        createInitialProjections(player, projectionCount, legacySeed);
    return EntropyIceTimelineState.active(false, storedStacks, projections);
  }

  private static EntropyIceTimelineState ensureActiveState(
      ServerPlayer player, MobEffectInstance control) {
    EntropyIceTimelineState state = existingState(player);
    if (EntropyIceTimelineState.isValid(state) && state.phase() != Phase.ESCAPING) {
      return state;
    }
    Integer legacyStacks =
        player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER);
    state =
        createLegacyState(
            player,
            legacyStacks == null ? 0 : EntropyIceStackService.clampStacks(legacyStacks),
            control);
    if (EntropyIceTimelineState.isValid(state)) {
      storeState(player, state);
      clearLegacyAttachment(player);
    }
    return state;
  }

  private static Vec3 findSafeProjectionPosition(
      ServerPlayer player, Vec3 desired, int projectionIndex, long visualSeed) {
    if (isSafePlayerPosition(player, desired)) {
      return desired;
    }

    for (int vertical = -1; vertical <= 2; vertical++) {
      for (int radialStep = 1; radialStep <= 3; radialStep++) {
        double radius = radialStep * (SAFE_SEARCH_RADIUS / 3.0);
        for (int angleStep = 0; angleStep < 8; angleStep++) {
          double angle =
              Math.PI * 2.0 * angleStep / 8.0
                  + projectionIndex * 0.61803398875
                  + (visualSeed & 255L) * 0.001;
          Vec3 candidate =
              desired.add(Math.cos(angle) * radius, vertical * 0.5, Math.sin(angle) * radius);
          if (isSafePlayerPosition(player, candidate)) {
            return candidate;
          }
        }
      }
    }

    double fallbackRadius = 2.75 * projectionSpacingScale(player);
    Vec3 deterministicFallback =
        player
            .position()
            .add(
                Math.cos(projectionIndex * 2.399963229728653) * fallbackRadius,
                0.0,
                Math.sin(projectionIndex * 2.399963229728653) * fallbackRadius);
    if (isSafePlayerPosition(player, deterministicFallback)) {
      return deterministicFallback;
    }
    return null;
  }

  private static Vec3 projectionRelativePosition(
      ServerPlayer player, long visualSeed, int motionPhaseTicks) {
    return TimelineProjectionState.orbitRelativePosition(visualSeed, motionPhaseTicks)
        .scale(projectionSpacingScale(player));
  }

  private static double projectionSpacingScale(ServerPlayer player) {
    double spacingScale =
        REFERENCE_PROJECTION_SPACING_SCALE
            * DragonVisualScale.relativeTo(player, DragonVisualScale.SCALE_AT_GROWTH_120);
    if (!Double.isFinite(spacingScale) || spacingScale <= 0.0) {
      return 1.0;
    }
    return Math.min(spacingScale, MAXIMUM_PROJECTION_SPACING_SCALE);
  }

  private static boolean isSafePlayerPosition(ServerPlayer player, Vec3 position) {
    if (position == null
        || !Double.isFinite(position.x)
        || !Double.isFinite(position.y)
        || !Double.isFinite(position.z)) {
      return false;
    }
    ServerLevel level = player.serverLevel();
    double horizontalSeparationSqr = position.subtract(player.position()).horizontalDistanceSqr();
    double separationScale = projectionSpacingScale(player) / REFERENCE_PROJECTION_SPACING_SCALE;
    double requiredSeparation =
        Math.max(MINIMUM_OWNER_SEPARATION * separationScale, player.getBbWidth() * 0.9);
    if (horizontalSeparationSqr < requiredSeparation * requiredSeparation) {
      return false;
    }
    BlockPos blockPos = BlockPos.containing(position);
    AABB movedBounds = player.getBoundingBox().move(position.subtract(player.position()));
    AABB visualBounds = movedBounds.move(0.0, PROJECTION_VISUAL_VERTICAL_OFFSET, 0.0);
    BlockPos minimumCorner = BlockPos.containing(movedBounds.minX, position.y, movedBounds.minZ);
    BlockPos maximumCorner = BlockPos.containing(movedBounds.maxX, position.y, movedBounds.maxZ);
    BlockPos minimumXMaximumZ = BlockPos.containing(movedBounds.minX, position.y, movedBounds.maxZ);
    BlockPos maximumXMinimumZ = BlockPos.containing(movedBounds.maxX, position.y, movedBounds.minZ);
    if (position.y < level.getMinBuildHeight() + 1.0
        || position.y + player.getBbHeight() >= level.getMaxBuildHeight() - 1.0
        || !isChunkLoaded(level, blockPos)
        || !isChunkLoaded(level, minimumCorner)
        || !isChunkLoaded(level, maximumCorner)
        || !isChunkLoaded(level, minimumXMaximumZ)
        || !isChunkLoaded(level, maximumXMinimumZ)
        || !level.getWorldBorder().isWithinBounds(movedBounds)
        || !level.getWorldBorder().isWithinBounds(visualBounds)) {
      return false;
    }
    return level.noCollision(player, movedBounds) && level.noCollision(player, visualBounds);
  }

  private static boolean isSafeEscapePosition(ServerPlayer player, Vec3 position) {
    if (!isSafePlayerPosition(player, position)) {
      return false;
    }
    ServerLevel level = player.serverLevel();
    BlockPos start = BlockPos.containing(position);
    for (int distance = 1; distance <= 8; distance++) {
      BlockPos floorPosition = start.below(distance);
      if (!isChunkLoaded(level, floorPosition)) {
        return false;
      }
      if (!level.getBlockState(floorPosition).getCollisionShape(level, floorPosition).isEmpty()) {
        return true;
      }
    }
    return false;
  }

  private static boolean isChunkLoaded(ServerLevel level, BlockPos position) {
    return level.hasChunk(
        SectionPos.blockToSectionCoord(position.getX()),
        SectionPos.blockToSectionCoord(position.getZ()));
  }

  private static boolean removeControlForTerminalTransition(ServerPlayer player) {
    if (!player.hasEffect(EIDEffects.TIMELINE_EFFECT)) {
      return true;
    }
    UUID playerId = player.getUUID();
    SUPPRESSING_REMOVAL.add(playerId);
    try {
      return player.removeEffect(EIDEffects.TIMELINE_EFFECT)
          && !player.hasEffect(EIDEffects.TIMELINE_EFFECT);
    } finally {
      SUPPRESSING_REMOVAL.remove(playerId);
    }
  }

  private static boolean isActiveWithControl(ServerPlayer player, EntropyIceTimelineState state) {
    return EntropyIceTimelineState.isValid(state)
        && state.phase() != Phase.ESCAPING
        && state.remainingProjectionCount() > 0
        && player.hasEffect(EIDEffects.TIMELINE_EFFECT);
  }

  private static boolean hasAttributedAttacker(DamageSource source) {
    Entity directEntity = source.getDirectEntity();
    if (directEntity instanceof Projectile projectile) {
      return projectile.getOwner() != null;
    }
    return source.getEntity() != null;
  }

  private static boolean isAvatarSettlement(DamageSource source) {
    return source
        .typeHolder()
        .unwrapKey()
        .filter(EIDDamageTypes.ENTROPY_ICE_AVATAR::equals)
        .isPresent();
  }

  private static boolean isValidCaster(ServerPlayer player) {
    return player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && !ExileService.isExiled(player)
        && PlayerUtil.playerIsEntropyIceDragon(player)
        && DragonStateProvider.getData(player).getGrowth() >= ADULT_GROWTH;
  }

  private static void spawnCastParticles(ServerPlayer player, EntropyIceTimelineState state) {
    ServerLevel level = player.serverLevel();
    DustParticleOptions dust = state.highEntropy() ? HIGH_DUST : LOW_DUST;
    double rangeMultiplier = DragonVisualScale.particleRangeMultiplier(player);
    level.sendParticles(
        dust,
        player.getX(),
        player.getY() + player.getBbHeight() * 0.5,
        player.getZ(),
        DragonVisualScale.particleCount(player, Math.min(48, 8 + state.initialProjectionCount())),
        0.8 * rangeMultiplier,
        0.6 * rangeMultiplier,
        0.8 * rangeMultiplier,
        0.03);
    level.sendParticles(
        ParticleTypes.SNOWFLAKE,
        player.getX(),
        player.getY() + player.getBbHeight() * 0.5,
        player.getZ(),
        DragonVisualScale.particleCount(player, Math.min(32, 6 + state.initialProjectionCount())),
        0.7 * rangeMultiplier,
        0.5 * rangeMultiplier,
        0.7 * rangeMultiplier,
        0.025);
  }

  private static void spawnProjectionBreak(ServerLevel level, Vec3 position, boolean highEntropy) {
    EIDSoundscapes.playTimelineShatter(level, position, 0.9F + level.random.nextFloat() * 0.2F);
    Vec3 visualPosition = position.add(0.0, PROJECTION_VISUAL_VERTICAL_OFFSET + 0.25, 0.0);
    // Directed facets retain the silhouette's center before peeling into separate time shards.
    for (int index = 0; index < 8; index++) {
      double angle = index * Math.PI * 0.25;
      Vec3 outward = new Vec3(Math.cos(angle), (index % 2 == 0 ? 0.6 : -0.3), Math.sin(angle));
      Vec3 shard = visualPosition.add(outward.scale(0.22));
      level.sendParticles(
          highEntropy ? HIGH_DUST : LOW_DUST,
          shard.x,
          shard.y,
          shard.z,
          0,
          outward.x,
          outward.y,
          outward.z,
          0.12);
      level.sendParticles(
          ParticleTypes.END_ROD,
          shard.x,
          shard.y,
          shard.z,
          0,
          outward.x,
          outward.y,
          outward.z,
          0.075);
    }
    level.sendParticles(
        ParticleTypes.SNOWFLAKE,
        visualPosition.x,
        visualPosition.y,
        visualPosition.z,
        6,
        0.38,
        0.5,
        0.38,
        0.065);
    level.sendParticles(
        ParticleTypes.END_ROD,
        visualPosition.x,
        visualPosition.y,
        visualPosition.z,
        4,
        0.28,
        0.4,
        0.28,
        0.035);
    level.sendParticles(
        highEntropy ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.ELECTRIC_SPARK,
        visualPosition.x,
        visualPosition.y,
        visualPosition.z,
        4,
        0.3,
        0.42,
        0.3,
        0.04);
  }

  private static void spawnEscapePath(
      ServerLevel level, Vec3 origin, Vec3 destination, boolean highEntropy) {
    double distance = origin.distanceTo(destination);
    int segments = Math.clamp((int) Math.ceil(distance * 2.0), 4, 48);
    DustParticleOptions dust = highEntropy ? HIGH_DUST : LOW_DUST;
    for (int index = 0; index <= segments; index++) {
      double progress = (double) index / segments;
      Vec3 position = origin.lerp(destination, progress).add(0.0, 0.75, 0.0);
      level.sendParticles(dust, position.x, position.y, position.z, 1, 0.08, 0.08, 0.08, 0.0);
      if ((index & 1) == 0) {
        level.sendParticles(
            ParticleTypes.SNOWFLAKE, position.x, position.y, position.z, 1, 0.08, 0.08, 0.08, 0.0);
      }
    }
  }

  private static long mixSeed(long baseSeed, int index) {
    long mixed = baseSeed + 0x9E3779B97F4A7C15L * (index + 1L);
    mixed ^= mixed >>> 30;
    mixed *= 0xBF58476D1CE4E5B9L;
    mixed ^= mixed >>> 27;
    mixed *= 0x94D049BB133111EBL;
    return mixed ^ (mixed >>> 31);
  }

  private static MobEffectInstance copyEffect(MobEffectInstance effect) {
    return effect == null ? null : new MobEffectInstance(effect);
  }

  private static void restorePreviousControl(
      ServerPlayer player,
      MobEffectInstance previousControl,
      EntropyIceTimelineState previousState) {
    if (previousControl != null && EntropyIceTimelineState.isValid(previousState)) {
      storeState(player, previousState);
      player.forceAddEffect(previousControl, null);
      if (player.getEffect(EIDEffects.TIMELINE_EFFECT) == previousControl) {
        return;
      }
    }
    clearState(player);
    if (player.hasEffect(EIDEffects.TIMELINE_EFFECT)) {
      removeControlForTerminalTransition(player);
    }
  }

  private static void rollbackCast(
      ServerPlayer player,
      int previousStacks,
      double previousEntropy,
      MobEffectInstance previousControl,
      EntropyIceTimelineState previousState) {
    EntropyIceStackService.setStacks(player, previousStacks);
    EntropyAttachmentHandler.setEntropy(player, previousEntropy);
    restorePreviousControl(player, previousControl, previousState);
    EntropyIceTimelineState restoredState = existingState(player);
    if (EntropyIceTimelineState.isValid(restoredState)
        && player.hasEffect(EIDEffects.TIMELINE_EFFECT)) {
      OrbitingMirrorImageItemDisplayManager.getInstance().reconcile(player, restoredState);
    } else {
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    }
  }

  private static void rollbackEscape(
      ServerPlayer player,
      Vec3 origin,
      float previousFallDistance,
      MobEffectInstance previousControl,
      EntropyIceTimelineState previousState) {
    try {
      player.teleportTo(origin.x, origin.y, origin.z);
      player.fallDistance = previousFallDistance;
      storeState(player, previousState);
      UUID playerId = player.getUUID();
      REPLACING_CONTROL.add(playerId);
      try {
        player.forceAddEffect(previousControl, null);
        if (player.getEffect(EIDEffects.TIMELINE_EFFECT) != previousControl) {
          throw new IllegalStateException("Timeline control could not be restored");
        }
      } finally {
        REPLACING_CONTROL.remove(playerId);
      }
      OrbitingMirrorImageItemDisplayManager.getInstance().reconcile(player, previousState);
    } catch (RuntimeException rollbackException) {
      log.error(
          "Could not roll back entropy ice timeline escape for {}",
          player.getUUID(),
          rollbackException);
      abandon(player);
    }
  }

  private static EntropyIceTimelineState existingState(ServerPlayer player) {
    return player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_TIMELINE_STATE);
  }

  private static void storeState(ServerPlayer player, EntropyIceTimelineState state) {
    player.setData(EIDAttachments.ENTROPY_ICE_TIMELINE_STATE, state);
  }

  private static void clearState(ServerPlayer player) {
    player.removeData(EIDAttachments.ENTROPY_ICE_TIMELINE_STATE);
  }

  private static void clearLegacyAttachment(ServerPlayer player) {
    player.removeData(EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER);
  }

  private static void abandon(ServerPlayer player) {
    UUID playerId = player.getUUID();
    ESCAPE_COMMIT_GAME_TIME.remove(playerId);
    SUPPRESSING_REMOVAL.add(playerId);
    try {
      clearState(player);
      clearLegacyAttachment(player);
      if (player.hasEffect(EIDEffects.TIMELINE_EFFECT)) {
        player.removeEffect(EIDEffects.TIMELINE_EFFECT);
      }
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(playerId);
    } finally {
      REPLACING_CONTROL.remove(playerId);
      SUPPRESSING_REMOVAL.remove(playerId);
    }
  }
}
