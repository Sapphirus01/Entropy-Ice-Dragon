package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyIceAvatarState;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyIceTimelineState;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyReverseScaleSnapshot;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyReverseScaleSnapshot.EffectCompanionState;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyReverseScaleSnapshot.Phase;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIceStormEffect;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIceScaleItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.EntropyIceScaleAppearance;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

/** Server-authoritative state machine for entropy reverse scale. */
@Slf4j
public final class EntropyReverseScaleService {
  private static final int INFINITE_DURATION = -1;
  private static final int MIN_AMPLIFIER = 0;
  private static final int MAX_AMPLIFIER = 3;
  private static final Set<UUID> RESTORING = ConcurrentHashMap.newKeySet();

  private EntropyReverseScaleService() {}

  /** Handles both the first anchor cast and the second restore-request cast. */
  public static void cast(ServerPlayer player, int abilityAmplifier) {
    if (!isValidCaster(player)) {
      return;
    }

    EntropyReverseScaleSnapshot snapshot = existingSnapshot(player);
    boolean hasControl = player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT);
    if (EntropyReverseScaleSnapshot.isValid(snapshot)) {
      if (snapshot.phase() == Phase.RESTORE_PENDING && hasControl) {
        player.setData(
            EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT, snapshot.withPhase(Phase.ANCHORED));
      }

      if (!hasControl) {
        requestRestore(player);
        return;
      }

      boolean removed = player.removeEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT);
      if (!removed || player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)) {
        EntropyReverseScaleSnapshot current = existingSnapshot(player);
        if (EntropyReverseScaleSnapshot.isValid(current)
            && current.phase() == Phase.RESTORE_PENDING) {
          player.setData(
              EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT, current.withPhase(Phase.ANCHORED));
        }
        reconcileDisplay(player);
      }
      return;
    }

    if (hasControl) {
      removeControlWithoutRestore(player, "control effect exists without a valid snapshot");
      return;
    }

    int amplifier = Math.clamp(abilityAmplifier, MIN_AMPLIFIER, MAX_AMPLIFIER);
    EntropyReverseScaleSnapshot captured = captureSnapshot(player);
    if (!captured.valid()) {
      log.warn("Could not capture entropy reverse scale snapshot for {}", player.getUUID());
      return;
    }

    player.setData(EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT, captured);
    boolean applied =
        player.addEffect(
            new MobEffectInstance(
                EIDEffects.ENTROPY_ICE_SCALE_EFFECT,
                INFINITE_DURATION,
                amplifier,
                false,
                true,
                true));
    if (!applied && !player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)) {
      player.removeData(EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT);
      return;
    }
    EntropyIceScaleAppearance.beginCast(player);
    OrbitingEntropyIceScaleItemDisplayManager.getInstance().reconcile(player, amplifier);
    EIDSoundscapes.playReverseScaleRecord(player.serverLevel(), player.position());
  }

  /** Captures all rollback fields before the control effect is applied. */
  public static EntropyReverseScaleSnapshot captureSnapshot(ServerPlayer player) {
    List<MobEffectInstance> effects =
        player.getActiveEffects().stream()
            .filter(EntropyReverseScaleService::isSnapshotSafeEffect)
            .limit(EntropyReverseScaleSnapshot.MAX_EFFECTS + 1L)
            .map(MobEffectInstance::new)
            .toList();
    if (effects.size() > EntropyReverseScaleSnapshot.MAX_EFFECTS) {
      return EntropyReverseScaleSnapshot.EMPTY;
    }

    EntropyIceAvatarState avatarState = EntropyIceAvatarService.snapshotState(player);
    float avatarDamage =
        EntropyIceAvatarState.isValid(avatarState) ? avatarState.accumulatedDamage() : 0.0F;

    EntropyIceTimelineState timelineState = EntropyIceTimelineService.snapshotState(player);
    Integer timelineStoredStacks =
        player.hasEffect(EIDEffects.TIMELINE_EFFECT)
            ? player.getExistingDataOrNull(
                EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER)
            : null;
    Integer stormStoredStacks =
        player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)
            ? player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT)
            : null;
    Boolean stormOnAttack =
        player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)
            ? player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK)
            : null;
    boolean stormChaosEnabled =
        player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)
            && EntropyIceStormService.chaosEnabled(player);
    int stormAttackCooldownTicks =
        player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)
            ? EntropyIceStormService.remainingAttackCooldownTicks(player)
            : -1;
    EffectCompanionState effectCompanions =
        new EffectCompanionState(
            normalizeStoredStacks(timelineStoredStacks),
            timelineState,
            normalizeStoredStacks(stormStoredStacks),
            Boolean.TRUE.equals(stormOnAttack),
            stormChaosEnabled,
            stormAttackCooldownTicks,
            avatarState);

    return EntropyReverseScaleSnapshot.anchored(
        player.getHealth(),
        player.getAbsorptionAmount(),
        player.getFoodData().getFoodLevel(),
        player.getFoodData().getSaturationLevel(),
        EntropyAttachmentHandler.getEntropy(player),
        effects,
        avatarDamage,
        effectCompanions);
  }

  /** Marks one persistent pending restore. Safe to call repeatedly from Remove and Expired. */
  public static void requestRestore(ServerPlayer player) {
    if (RESTORING.contains(player.getUUID())) {
      return;
    }

    EntropyReverseScaleSnapshot snapshot = existingSnapshot(player);
    if (!EntropyReverseScaleSnapshot.isValid(snapshot)) {
      OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(player);
      return;
    }
    if (!player.isAlive()) {
      abandonSnapshot(player);
      return;
    }
    if (snapshot.phase() != Phase.RESTORE_PENDING) {
      player.setData(
          EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT, snapshot.withPhase(Phase.RESTORE_PENDING));
    }
    OrbitingEntropyIceScaleItemDisplayManager.getInstance().beginReturn(player);
  }

  /** Runs from the server player post-tick, after command/curative effect iteration has ended. */
  public static void processPendingRestore(ServerPlayer player) {
    EntropyReverseScaleSnapshot snapshot = existingSnapshot(player);
    if (!EntropyReverseScaleSnapshot.isValid(snapshot)) {
      if (snapshot != null && snapshot.valid()) {
        if (player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)) {
          removeControlWithoutRestore(player, "pending snapshot failed validation");
        } else {
          abandonSnapshot(player);
        }
      }
      return;
    }
    if (snapshot.phase() != Phase.RESTORE_PENDING || RESTORING.contains(player.getUUID())) {
      return;
    }
    if (!player.isAlive()) {
      abandonSnapshot(player);
      return;
    }
    if (player.isRemoved()) {
      return;
    }

    if (player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)) {
      player.setData(
          EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT, snapshot.withPhase(Phase.ANCHORED));
      reconcileDisplay(player);
      return;
    }

    restoreSnapshot(player, snapshot);
  }

  /** Performs one incremental restore; the persistent snapshot is consumed in all exit paths. */
  public static void restoreSnapshot(ServerPlayer player, EntropyReverseScaleSnapshot snapshot) {
    EntropyReverseScaleSnapshot current = existingSnapshot(player);
    if (current != snapshot
        || !EntropyReverseScaleSnapshot.isValid(snapshot)
        || snapshot.phase() != Phase.RESTORE_PENDING
        || player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)
        || !RESTORING.add(player.getUUID())) {
      return;
    }

    try {
      restoreEffectsIncrementally(player, snapshot);
      EntropyAttachmentHandler.setEntropy(player, snapshot.entropy());
      EntropyTransitionService.observeWithoutReward(player);

      int foodLevel = Math.clamp(snapshot.foodLevel(), 0, 20);
      float saturation = Math.clamp(snapshot.saturation(), 0.0F, foodLevel);
      player.getFoodData().setFoodLevel(foodLevel);
      player.getFoodData().setSaturation(saturation);

      float maximumHealth = player.getMaxHealth();
      if (Float.isFinite(maximumHealth) && maximumHealth > 0.0F) {
        player.setHealth(
            Math.clamp(snapshot.health(), Math.min(0.001F, maximumHealth), maximumHealth));
        player.setAbsorptionAmount(Math.max(0.0F, snapshot.absorption()));
      } else {
        log.warn(
            "Skipped invalid health restore for {}: maxHealth={}", player.getUUID(), maximumHealth);
      }
      EIDSoundscapes.playReverseScaleRestore(player.serverLevel(), player.position());
    } catch (RuntimeException exception) {
      log.error("Entropy reverse scale restore failed for {}", player.getUUID(), exception);
    } finally {
      try {
        player.removeData(EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT);
        cleanupLegacyAttachments(player);
        OrbitingEntropyIceScaleItemDisplayManager.getInstance().beginReturn(player);
      } finally {
        RESTORING.remove(player.getUUID());
      }
    }
  }

  /** Migrates a complete legacy six-attachment snapshot without creating defaults. */
  public static boolean migrateLegacySnapshot(ServerPlayer player) {
    boolean hasAnyLegacy = hasAnyLegacyAttachment(player);
    if (!hasAnyLegacy) {
      return false;
    }
    if (!player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)) {
      cleanupLegacyAttachments(player);
      return false;
    }
    if (!hasCompleteLegacySnapshot(player)) {
      removeControlWithoutRestore(player, "legacy snapshot is incomplete");
      return false;
    }

    Float health = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_SCALE_HEALTH);
    Float absorption = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_SCALE_ABSORPTION);
    Integer foodLevel = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_SCALE_FOODLEVEL);
    Float saturation = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_SCALE_SATURATION);
    Double entropy = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_SCALE_ENTROPY);
    List<MobEffectInstance> effects =
        player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_SCALE_MOBEFFECTINSTANCES);

    if (health == null
        || !Float.isFinite(health)
        || health <= 0.0F
        || absorption == null
        || !Float.isFinite(absorption)
        || absorption < 0.0F
        || foodLevel == null
        || foodLevel < 0
        || foodLevel > 20
        || saturation == null
        || !Float.isFinite(saturation)
        || saturation < 0.0F
        || saturation > foodLevel
        || entropy == null
        || !Double.isFinite(entropy)
        || Double.compare(entropy, EntropyAttachmentHandler.clamp(entropy)) != 0
        || effects == null
        || effects.size() > EntropyReverseScaleSnapshot.MAX_EFFECTS
        || effects.stream().anyMatch(effect -> effect == null)) {
      removeControlWithoutRestore(player, "legacy snapshot is invalid");
      return false;
    }

    List<MobEffectInstance> safeEffects =
        effects.stream()
            .filter(EntropyReverseScaleService::isLegacySnapshotSafeEffect)
            .map(MobEffectInstance::new)
            .toList();
    EntropyReverseScaleSnapshot migrated =
        EntropyReverseScaleSnapshot.anchored(
            health,
            absorption,
            foodLevel,
            saturation,
            entropy,
            safeEffects,
            0.0F,
            EffectCompanionState.EMPTY);
    if (!migrated.valid()) {
      removeControlWithoutRestore(player, "legacy snapshot could not be migrated");
      return false;
    }

    player.setData(EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT, migrated);
    cleanupLegacyAttachments(player);
    return true;
  }

  /** Coordinates migration and persisted state whenever a server player becomes available. */
  public static void reconcileAvailablePlayer(ServerPlayer player) {
    EntropyReverseScaleSnapshot snapshot = existingSnapshot(player);
    if (!EntropyReverseScaleSnapshot.isValid(snapshot)) {
      player.removeData(EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT);
      migrateLegacySnapshot(player);
      snapshot = existingSnapshot(player);
    } else {
      cleanupLegacyAttachments(player);
    }

    if (!EntropyReverseScaleSnapshot.isValid(snapshot)) {
      if (player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)) {
        removeControlWithoutRestore(player, "control effect exists without snapshot data");
      } else {
        OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(player);
      }
      return;
    }

    if (snapshot.phase() == Phase.RESTORE_PENDING) {
      processPendingRestore(player);
    } else if (!player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)) {
      requestRestore(player);
      processPendingRestore(player);
    } else {
      reconcileDisplay(player);
    }
  }

  public static boolean hasPendingRestore(ServerPlayer player) {
    EntropyReverseScaleSnapshot snapshot = existingSnapshot(player);
    return snapshot != null && snapshot.valid() && snapshot.phase() == Phase.RESTORE_PENDING;
  }

  public static boolean isAnchored(ServerPlayer player) {
    EntropyReverseScaleSnapshot snapshot = existingSnapshot(player);
    return EntropyReverseScaleSnapshot.isValid(snapshot)
        && snapshot.phase() == Phase.ANCHORED
        && player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT);
  }

  public static boolean isRestoring(ServerPlayer player) {
    return RESTORING.contains(player.getUUID());
  }

  public static State state(ServerPlayer player) {
    if (RESTORING.contains(player.getUUID())) {
      return State.RESTORING;
    }
    EntropyReverseScaleSnapshot snapshot = existingSnapshot(player);
    if (!EntropyReverseScaleSnapshot.isValid(snapshot)) {
      return State.IDLE;
    }
    return snapshot.phase() == Phase.RESTORE_PENDING ? State.RESTORE_PENDING : State.ANCHORED;
  }

  public static void reconcileDisplay(ServerPlayer player) {
    if (!isAnchored(player) || ExileService.isExiled(player)) {
      OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(player);
      return;
    }
    MobEffectInstance control = player.getEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT);
    if (control != null) {
      OrbitingEntropyIceScaleItemDisplayManager.getInstance()
          .reconcile(player, control.getAmplifier());
    }
  }

  /** Death is not a restore path and the snapshot must not reach the respawned player. */
  public static void onPlayerDeath(ServerPlayer player) {
    abandonSnapshot(player);
  }

  /** Species changes discard the snapshot before removing its control, so no restore is queued. */
  public static void clearForSpeciesChange(ServerPlayer player) {
    abandonSnapshot(player);
    player.removeEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT);
  }

  public static void clearDeathClone(ServerPlayer original, ServerPlayer clone) {
    original.removeData(EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT);
    clone.removeData(EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT);
    RESTORING.remove(original.getUUID());
    cleanupLegacyAttachments(original);
    cleanupLegacyAttachments(clone);
    OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(original);
  }

  private static boolean isValidCaster(ServerPlayer player) {
    return player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && !ExileService.isExiled(player)
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  private static void restoreEffectsIncrementally(
      ServerPlayer player, EntropyReverseScaleSnapshot snapshot) {
    boolean timelineControlWasSaved =
        snapshot.mobEffects().stream().anyMatch(effect -> effect.is(EIDEffects.TIMELINE_EFFECT));
    for (MobEffectInstance savedEffect : snapshot.mobEffects()) {
      if (!isSnapshotSafeEffect(savedEffect)) {
        continue;
      }

      if (savedEffect.is(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
        EntropyIceAvatarState savedAvatarState = snapshot.effectCompanions().avatarState();
        if (!EntropyIceAvatarState.isValid(savedAvatarState)) {
          savedAvatarState =
              EntropyIceAvatarService.legacySnapshotState(
                  savedEffect, snapshot.avatarDamage(), snapshot.entropy());
        }
        try {
          if (!EntropyIceAvatarService.restoreControlEffect(
              player, savedEffect, savedAvatarState)) {
            log.warn("Could not restore entropy ice avatar for {}", player.getUUID());
          }
        } catch (RuntimeException exception) {
          log.warn("Could not restore entropy ice avatar for {}", player.getUUID(), exception);
        }
        continue;
      }

      if (savedEffect.is(EIDEffects.TIMELINE_EFFECT)) {
        EntropyIceTimelineState savedTimelineState = snapshot.effectCompanions().timelineState();
        if (!EntropyIceTimelineState.isValid(savedTimelineState)) {
          savedTimelineState =
              EntropyIceTimelineService.legacySnapshotState(
                  player, savedEffect, snapshot.effectCompanions().timelineStoredStacks());
        }
        try {
          boolean restored =
              savedTimelineState.phase() == EntropyIceTimelineState.Phase.ESCAPING
                  ? EntropyIceTimelineService.restoreEscapingState(player, savedTimelineState)
                  : EntropyIceTimelineService.restoreControlEffect(
                      player, savedEffect, savedTimelineState);
          if (!restored) {
            log.warn("Could not restore entropy ice timeline for {}", player.getUUID());
          }
        } catch (RuntimeException exception) {
          log.warn("Could not restore entropy ice timeline for {}", player.getUUID(), exception);
        }
        continue;
      }

      if (savedEffect.is(EIDEffects.ENTROPY_ICE_EFFECT)) {
        try {
          EntropyIceStackService.restoreStacksFromEffect(player, savedEffect);
        } catch (RuntimeException exception) {
          log.warn("Could not restore entropy ice stacks for {}", player.getUUID(), exception);
        }
        continue;
      }

      boolean alreadyActive = player.hasEffect(savedEffect.getEffect());
      try {
        player.addEffect(new MobEffectInstance(savedEffect));
        if (!alreadyActive && player.hasEffect(savedEffect.getEffect())) {
          if (savedEffect.is(EIDEffects.ENTROPY_ICE_STORM_EFFECT)) {
            EntropyIceStormEffect.restoreFromSnapshot(
                player,
                snapshot.effectCompanions().stormStoredStacks(),
                snapshot.effectCompanions().stormOnAttack(),
                snapshot.effectCompanions().stormChaosEnabled(),
                snapshot.effectCompanions().stormAttackCooldownTicks());
          }
        }
      } catch (RuntimeException exception) {
        log.warn(
            "Could not restore mob effect {} for {}",
            savedEffect.getEffect(),
            player.getUUID(),
            exception);
      }
    }

    EntropyIceTimelineState savedTimelineState = snapshot.effectCompanions().timelineState();
    if (!timelineControlWasSaved
        && EntropyIceTimelineState.isValid(savedTimelineState)
        && savedTimelineState.phase() == EntropyIceTimelineState.Phase.ESCAPING) {
      try {
        if (!EntropyIceTimelineService.restoreEscapingState(player, savedTimelineState)) {
          log.warn("Could not restore entropy ice timeline immunity for {}", player.getUUID());
        }
      } catch (RuntimeException exception) {
        log.warn(
            "Could not restore entropy ice timeline immunity for {}", player.getUUID(), exception);
      }
    }
  }

  private static boolean isSnapshotSafeEffect(MobEffectInstance effect) {
    return !effect.is(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)
        && !effect.is(EIDEffects.CORE_STRAIN_EFFECT)
        && !effect.is(EIDEffects.CORE_STABILITY_EFFECT)
        && !effect.is(EIDEffects.THERMAL_SEAL_EFFECT)
        && !effect.is(EIDEffects.ORDER_ECHO_EFFECT)
        && !effect.is(EIDEffects.CHAOS_PULSE_EFFECT)
        && !effect.is(EIDEffects.RESIDUAL_SHELL_EFFECT)
        && !effect.is(EIDEffects.ENTROPY_REVERSE_SCALE_CAST_EFFECT)
        && !effect.is(EIDEffects.ENTROPY_ICE_AREA_CAST_EFFECT)
        && !effect.is(EIDEffects.ENTROPY_ICE_AVATAR_CAST_EFFECT)
        && !effect.is(EIDEffects.ENTROPY_ICE_TIMELINE_CAST_EFFECT)
        && !effect.is(EIDEffects.ENTROPY_EXILE_BREATH_CONTROL_EFFECT)
        && !effect.is(EIDEffects.ENTROPY_ORDER_MISSILE_EFFECT)
        && !effect.is(EIDEffects.ENTROPY_ICE_CONDENSATION_EFFECT);
  }

  private static boolean isLegacySnapshotSafeEffect(MobEffectInstance effect) {
    return isSnapshotSafeEffect(effect)
        && !effect.is(EIDEffects.TIMELINE_EFFECT)
        && !effect.is(EIDEffects.ENTROPY_ICE_STORM_EFFECT);
  }

  private static int normalizeStoredStacks(Integer stacks) {
    return stacks == null ? 0 : EntropyIceStackService.clampStacks(stacks);
  }

  private static EntropyReverseScaleSnapshot existingSnapshot(ServerPlayer player) {
    return player.getExistingDataOrNull(EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT);
  }

  private static boolean hasAnyLegacyAttachment(ServerPlayer player) {
    return player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_HEALTH)
        || player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_ABSORPTION)
        || player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_FOODLEVEL)
        || player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_SATURATION)
        || player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_ENTROPY)
        || player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_MOBEFFECTINSTANCES);
  }

  private static boolean hasCompleteLegacySnapshot(ServerPlayer player) {
    return player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_HEALTH)
        && player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_ABSORPTION)
        && player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_FOODLEVEL)
        && player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_SATURATION)
        && player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_ENTROPY)
        && player.hasData(EIDAttachments.ENTROPY_ICE_SCALE_MOBEFFECTINSTANCES);
  }

  private static void cleanupLegacyAttachments(ServerPlayer player) {
    player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_HEALTH);
    player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_ABSORPTION);
    player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_FOODLEVEL);
    player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_SATURATION);
    player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_ENTROPY);
    player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_MOBEFFECTINSTANCES);
  }

  private static void removeControlWithoutRestore(ServerPlayer player, String reason) {
    log.warn("Discarding entropy reverse scale state for {}: {}", player.getUUID(), reason);
    player.removeData(EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT);
    cleanupLegacyAttachments(player);
    RESTORING.add(player.getUUID());
    try {
      player.removeEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT);
    } finally {
      RESTORING.remove(player.getUUID());
      OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(player);
    }
  }

  private static void abandonSnapshot(ServerPlayer player) {
    player.removeData(EIDAttachments.ENTROPY_REVERSE_SCALE_SNAPSHOT);
    cleanupLegacyAttachments(player);
    RESTORING.remove(player.getUUID());
    OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(player);
  }

  public enum State {
    IDLE,
    ANCHORED,
    RESTORE_PENDING,
    RESTORING
  }
}
