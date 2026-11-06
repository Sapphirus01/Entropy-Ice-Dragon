package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.network.syncing.SyncCooldown;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyIceAvatarState;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyIceAvatarState.Phase;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload;
import by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload.Kind;
import by.sapphirus.entropy_ice_dragon.sound.EIDSounds;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-authoritative lifecycle and settlement state machine for entropy ice avatar. */
public final class EntropyIceAvatarService {
  public static final ResourceLocation ABILITY_ID =
      Entropy_ice_dragon.dragonSurvivalId("entropy_ice_avatar");

  private static final int DURATION_TICKS = 600;
  private static final double HIGH_ENTROPY_THRESHOLD = 13.0;
  private static final double BASE_REDUCTION_PER_LEVEL = 0.15;
  private static final double HIGH_ENTROPY_REDUCTION_RETAINED = 0.4;
  private static final Set<UUID> SETTLING = ConcurrentHashMap.newKeySet();
  private static final Set<UUID> SUPPRESSING_REMOVAL_SETTLEMENT = ConcurrentHashMap.newKeySet();

  private EntropyIceAvatarService() {}

  /** Handles the instantaneous Dragon Survival adapter after a successful first cast. */
  public static void cast(ServerPlayer player, int abilityAmplifier) {
    if (!isValidCaster(player)) {
      return;
    }
    if (player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
      return;
    }

    int skillLevel =
        Math.clamp(
            abilityAmplifier + 1,
            EntropyIceAvatarState.MIN_SKILL_LEVEL,
            EntropyIceAvatarState.MAX_SKILL_LEVEL);
    boolean highEntropy = EntropyAttachmentHandler.getEntropy(player) >= HIGH_ENTROPY_THRESHOLD;
    EntropyIceAvatarState state = EntropyIceAvatarState.active(skillLevel, highEntropy);
    if (!EntropyIceAvatarState.isValid(state)) {
      return;
    }

    storeState(player, state);
    syncVisualBand(player, state);
    boolean applied =
        player.addEffect(
            new MobEffectInstance(
                EIDEffects.ENTROPY_ICE_AVATAR_EFFECT,
                DURATION_TICKS,
                skillLevel - 1,
                false,
                false,
                true));
    if (!applied && !player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
      clearState(player);
    } else {
      EIDSoundscapes.playAvatarShell(player.serverLevel(), player.position(), highEntropy);
      EntropyDefenseVisualPayload.avatar(player, Kind.AVATAR_START, highEntropy, Vec3.ZERO, 0);
    }
  }

  /**
   * Advances only the persisted server timer; client presentation has its own client-only event.
   */
  public static boolean tick(ServerPlayer player) {
    MobEffectInstance control = player.getEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
    if (control == null) {
      return false;
    }

    EntropyIceAvatarState state = ensureState(player, control);
    if (!EntropyIceAvatarState.isValid(state)) {
      return false;
    }
    if (state.phase() == Phase.SETTLEMENT_PENDING) {
      state = state.withPhase(Phase.ACTIVE);
    }

    int progress = state.generationProgressTicks() + 1;
    if (progress >= state.generationIntervalTicks()) {
      int previousStacks = EntropyIceStackService.getStacks(player);
      EntropyIceStackService.addStacks(player, state.highEntropy() ? 2 : 1);
      if (EntropyIceStackService.getStacks(player) > previousStacks) {
        EntropyDefenseVisualPayload.avatar(
            player, Kind.AVATAR_STACK, state.highEntropy(), Vec3.ZERO, 0);
      }
      progress -= state.generationIntervalTicks();
    }
    EntropyIceAvatarState advanced = state.withGenerationProgressTicks(progress);
    if (EntropyIceAvatarState.isValid(advanced)) {
      storeState(player, advanced);
    }
    return true;
  }

  /** Returns true when this damage occurrence belongs to an active avatar and must be zeroed. */
  public static boolean absorbDamage(
      ServerPlayer player, float pendingDamage, DamageSource source) {
    if (SETTLING.contains(player.getUUID())
        || !player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
      return false;
    }

    MobEffectInstance control = player.getEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
    EntropyIceAvatarState state = ensureState(player, control);
    if (!EntropyIceAvatarState.isValid(state)) {
      return false;
    }

    if (Float.isFinite(pendingDamage) && pendingDamage > 0.0F) {
      double accumulated = (double) state.accumulatedDamage() + pendingDamage;
      if (Double.isFinite(accumulated) && accumulated >= 0.0) {
        float boundedDamage =
            (float) Math.min(accumulated, EntropyIceAvatarState.MAX_ACCUMULATED_DAMAGE);
        EntropyIceAvatarState updated = state.withAccumulatedDamage(boundedDamage);
        if (EntropyIceAvatarState.isValid(updated)) {
          storeState(player, updated);
          Vec3 sourcePosition = source.getSourcePosition();
          Vec3 direction =
              sourcePosition == null
                  ? player.getLookAngle().scale(-1)
                  : sourcePosition.subtract(player.position());
          EntropyDefenseVisualPayload.avatar(
              player,
              Kind.AVATAR_HIT,
              state.highEntropy(),
              direction,
              pendingDamage / Math.max(1.0F, player.getMaxHealth()));
        }
      }
    }
    return true;
  }

  /** Marks a cancellable Remove/Expired event without applying damage inside the event callback. */
  public static void onRemovalScheduled(ServerPlayer player, MobEffectInstance removedEffect) {
    if (SUPPRESSING_REMOVAL_SETTLEMENT.contains(player.getUUID())
        || removedEffect == null
        || !removedEffect.is(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
      return;
    }

    EntropyIceAvatarState state = ensureState(player, removedEffect);
    if (EntropyIceAvatarState.isValid(state) && state.phase() != Phase.SETTLEMENT_PENDING) {
      storeState(player, state.withPhase(Phase.SETTLEMENT_PENDING));
    }
  }

  /** Runs after effect-map mutation and confirms cancellation, replacement, or final removal. */
  public static void processPendingSettlement(ServerPlayer player) {
    EntropyIceAvatarState state = existingState(player);
    if (!EntropyIceAvatarState.isValid(state) || state.phase() != Phase.SETTLEMENT_PENDING) {
      return;
    }
    if (player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
      rollbackPendingRemoval(player);
      return;
    }
    settle(player, state);
  }

  public static void onPlayerPostTick(ServerPlayer player) {
    if (!player.isAlive()) {
      abandon(player);
      return;
    }
    EntropyIceAvatarState state = existingState(player);
    boolean hasControl = player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
    if (EntropyIceAvatarState.isValid(state)) {
      if (state.phase() == Phase.SETTLEMENT_PENDING) {
        processPendingSettlement(player);
      } else if (!hasControl) {
        // An active state without a removal event is stale persisted data, not proof of damage due.
        clearState(player);
      }
    } else if (hasControl) {
      reconcileAvailablePlayer(player);
    } else {
      clearLegacyAttachments(player);
      clearVisualBand(player);
    }
  }

  /** Rebuilds or migrates state on login, dimension changes, and non-death clones. */
  public static void reconcileAvailablePlayer(ServerPlayer player) {
    if (!player.isAlive()) {
      abandon(player);
      return;
    }
    MobEffectInstance control = player.getEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
    EntropyIceAvatarState state = existingState(player);
    if (control == null) {
      if (EntropyIceAvatarState.isValid(state)
          && state.phase() == Phase.SETTLEMENT_PENDING
          && player.isAlive()) {
        processPendingSettlement(player);
      } else {
        clearState(player);
      }
      return;
    }

    if (!EntropyIceAvatarState.isValid(state)) {
      state = ensureState(player, control);
    }
    if (!EntropyIceAvatarState.isValid(state)) {
      clearState(player);
      return;
    }
    if (state.phase() == Phase.SETTLEMENT_PENDING) {
      state = state.withPhase(Phase.ACTIVE);
      storeState(player, state);
    }
    syncVisualBand(player, state);
    clearLegacyAttachments(player);
  }

  public static EntropyIceAvatarState snapshotState(ServerPlayer player) {
    MobEffectInstance control = player.getEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
    if (control == null) {
      return EntropyIceAvatarState.EMPTY;
    }
    return ensureState(player, control);
  }

  /** Installs a reverse-scale companion snapshot before its control effect is re-added. */
  private static boolean prepareRestore(ServerPlayer player, EntropyIceAvatarState state) {
    if (!EntropyIceAvatarState.isValid(state)) {
      return false;
    }
    storeState(player, state);
    syncVisualBand(player, state);
    clearLegacyAttachments(player);
    return true;
  }

  /** Replaces the avatar control instance exactly, without creating a gameplay removal. */
  public static boolean restoreControlEffect(
      ServerPlayer player, MobEffectInstance savedEffect, EntropyIceAvatarState state) {
    if (savedEffect == null
        || !savedEffect.is(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)
        || !EntropyIceAvatarState.isValid(state)) {
      return false;
    }

    EntropyIceAvatarState previousState = existingState(player);
    MobEffectInstance restoredEffect = new MobEffectInstance(savedEffect);
    try {
      prepareRestore(player, state);
      player.forceAddEffect(restoredEffect, null);
      if (player.getEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT) == restoredEffect) {
        return true;
      }
      restorePreviousState(player, previousState);
      return false;
    } catch (RuntimeException exception) {
      if (player.getEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT) != restoredEffect) {
        restorePreviousState(player, previousState);
      }
      throw exception;
    }
  }

  /** Builds a safe state for a 0.18.4 snapshot that only carried avatar damage. */
  public static EntropyIceAvatarState legacySnapshotState(
      MobEffectInstance savedEffect, float accumulatedDamage, double capturedEntropy) {
    int skillLevel =
        Math.clamp(
            savedEffect.getAmplifier() + 1,
            EntropyIceAvatarState.MIN_SKILL_LEVEL,
            EntropyIceAvatarState.MAX_SKILL_LEVEL);
    float safeDamage =
        Float.isFinite(accumulatedDamage) && accumulatedDamage >= 0.0F
            ? Math.min(accumulatedDamage, EntropyIceAvatarState.MAX_ACCUMULATED_DAMAGE)
            : 0.0F;
    boolean highEntropy =
        Double.isFinite(capturedEntropy) && capturedEntropy >= HIGH_ENTROPY_THRESHOLD;
    return EntropyIceAvatarState.restored(skillLevel, highEntropy, safeDamage, 0, Phase.ACTIVE);
  }

  public static boolean isCooldownReductionActive(ServerPlayer player) {
    EntropyIceAvatarState state = existingState(player);
    return player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)
        && EntropyIceAvatarState.isValid(state);
  }

  public static int halveCooldown(int cooldownTicks) {
    if (cooldownTicks <= 0) {
      return 0;
    }
    return (int) (((long) cooldownTicks + 1L) / 2L);
  }

  /** Publishes only the authoritative cooldown, without overwriting client cast/slot state. */
  public static void syncCooldown(ServerPlayer player, DragonAbilityInstance ability) {
    PacketDistributor.sendToPlayer(player, new SyncCooldown(ability.key(), ability.cooldown()));
  }

  public static boolean isHighEntropyVisual(Player player) {
    Boolean highEntropy =
        player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_AVATAR_HIGH_ENTROPY);
    return Boolean.TRUE.equals(highEntropy);
  }

  public static boolean hasSyncedVisual(Player player) {
    return player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_AVATAR_HIGH_ENTROPY) != null;
  }

  /** Death abandons delayed damage instead of turning respawn into a restore/settlement path. */
  public static void onPlayerDeath(ServerPlayer player) {
    abandon(player);
  }

  /** Species changes abandon accumulated damage without scheduling a settlement. */
  public static void clearForSpeciesChange(ServerPlayer player) {
    abandon(player);
  }

  /** Clears only process-local guards; persisted avatar state remains available for reconnect. */
  public static void onPlayerLogout(ServerPlayer player) {
    UUID playerId = player.getUUID();
    SETTLING.remove(playerId);
    SUPPRESSING_REMOVAL_SETTLEMENT.remove(playerId);
  }

  public static void clearDeathClone(ServerPlayer original, ServerPlayer clone) {
    abandon(original);
    abandon(clone);
  }

  private static void settle(ServerPlayer player, EntropyIceAvatarState state) {
    clearState(player);
    if (!player.isAlive() || player.isRemoved()) {
      return;
    }

    EntropyDefenseVisualPayload.avatar(
        player,
        Kind.AVATAR_END,
        state.highEntropy(),
        Vec3.ZERO,
        state.accumulatedDamage() / Math.max(1.0F, player.getMaxHealth()));

    player
        .serverLevel()
        .playSound(
            null,
            player.getX(),
            player.getY(),
            player.getZ(),
            EIDSounds.ENTROPY_ICE_AVATAR_SETTLE.get(),
            SoundSource.PLAYERS,
            0.85F,
            state.highEntropy() ? 0.72F : 0.9F);

    float finiteDamage = settlementDamage(state);
    if (!Float.isFinite(finiteDamage) || finiteDamage <= 0.0F) {
      return;
    }

    UUID playerId = player.getUUID();
    if (!SETTLING.add(playerId)) {
      return;
    }
    try {
      DamageSource source =
          new DamageSource(
              player
                  .registryAccess()
                  .registryOrThrow(Registries.DAMAGE_TYPE)
                  .getHolderOrThrow(EIDDamageTypes.ENTROPY_ICE_AVATAR));
      player.hurt(source, finiteDamage);
    } finally {
      SETTLING.remove(playerId);
    }
  }

  /**
   * Owner-only estimate before armor and external damage handlers; shares the settlement formula.
   */
  public static float projectedSettlementDamage(Player player) {
    var state = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_AVATAR_STATE);
    return EntropyIceAvatarState.isValid(state) ? settlementDamage(state) : 0.0F;
  }

  private static float settlementDamage(EntropyIceAvatarState state) {
    double reduction =
        BASE_REDUCTION_PER_LEVEL
            * state.skillLevel()
            * (state.highEntropy() ? HIGH_ENTROPY_REDUCTION_RETAINED : 1.0);
    double damage = state.accumulatedDamage() * Math.max(0.0, 1.0 - reduction);
    return Double.isFinite(damage)
        ? (float) Math.clamp(damage, 0.0, EntropyIceAvatarState.MAX_ACCUMULATED_DAMAGE)
        : 0.0F;
  }

  private static void rollbackPendingRemoval(ServerPlayer player) {
    EntropyIceAvatarState state = existingState(player);
    if (EntropyIceAvatarState.isValid(state)
        && state.phase() == Phase.SETTLEMENT_PENDING
        && player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
      EntropyIceAvatarState active = state.withPhase(Phase.ACTIVE);
      storeState(player, active);
      syncVisualBand(player, active);
    }
  }

  private static EntropyIceAvatarState ensureState(ServerPlayer player, MobEffectInstance control) {
    EntropyIceAvatarState state = existingState(player);
    if (EntropyIceAvatarState.isValid(state)) {
      return state;
    }
    if (state != null) {
      player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_STATE);
    }

    int skillLevel =
        Math.clamp(
            control.getAmplifier() + 1,
            EntropyIceAvatarState.MIN_SKILL_LEVEL,
            EntropyIceAvatarState.MAX_SKILL_LEVEL);
    int interval = EntropyIceAvatarState.generationIntervalTicks(skillLevel);
    int elapsedTicks =
        Math.max(0, DURATION_TICKS - Math.clamp(control.getDuration(), 0, DURATION_TICKS));
    int progressTicks = elapsedTicks % interval;
    Float legacyDamage = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_AVATAR_DAMAGE);
    float accumulatedDamage =
        legacyDamage != null && Float.isFinite(legacyDamage) && legacyDamage >= 0.0F
            ? Math.min(legacyDamage, EntropyIceAvatarState.MAX_ACCUMULATED_DAMAGE)
            : 0.0F;
    boolean highEntropy = EntropyAttachmentHandler.getEntropy(player) >= HIGH_ENTROPY_THRESHOLD;
    state =
        EntropyIceAvatarState.restored(
            skillLevel, highEntropy, accumulatedDamage, progressTicks, Phase.ACTIVE);
    if (EntropyIceAvatarState.isValid(state)) {
      storeState(player, state);
      syncVisualBand(player, state);
    }
    clearLegacyAttachments(player);
    return state;
  }

  private static EntropyIceAvatarState existingState(ServerPlayer player) {
    return player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_AVATAR_STATE);
  }

  private static void storeState(ServerPlayer player, EntropyIceAvatarState state) {
    player.setData(EIDAttachments.ENTROPY_ICE_AVATAR_STATE, state);
  }

  private static void syncVisualBand(ServerPlayer player, EntropyIceAvatarState state) {
    Boolean previous = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_AVATAR_HIGH_ENTROPY);
    if (previous == null || previous.booleanValue() != state.highEntropy()) {
      player.setData(EIDAttachments.ENTROPY_ICE_AVATAR_HIGH_ENTROPY, state.highEntropy());
    }
  }

  private static void clearVisualBand(ServerPlayer player) {
    if (player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_AVATAR_HIGH_ENTROPY) != null) {
      player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_HIGH_ENTROPY);
    }
  }

  private static void clearLegacyAttachments(ServerPlayer player) {
    player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_ENTROPY_ICE_AMPLIFIER);
    player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_DAMAGE);
    player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_ONHURT);
  }

  private static void clearState(ServerPlayer player) {
    player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_STATE);
    clearVisualBand(player);
    clearLegacyAttachments(player);
  }

  private static void restorePreviousState(
      ServerPlayer player, EntropyIceAvatarState previousState) {
    MobEffectInstance current = player.getEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
    if (current == null) {
      clearState(player);
      return;
    }
    if (EntropyIceAvatarState.isValid(previousState)) {
      storeState(player, previousState);
      syncVisualBand(player, previousState);
      return;
    }
    clearState(player);
    ensureState(player, current);
  }

  private static void abandon(ServerPlayer player) {
    UUID playerId = player.getUUID();
    SUPPRESSING_REMOVAL_SETTLEMENT.add(playerId);
    try {
      clearState(player);
      if (player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
        player.removeEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
      }
    } finally {
      SETTLING.remove(playerId);
      SUPPRESSING_REMOVAL_SETTLEMENT.remove(playerId);
    }
  }

  private static boolean isValidCaster(ServerPlayer player) {
    return player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && !ExileService.isExiled(player)
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }
}
