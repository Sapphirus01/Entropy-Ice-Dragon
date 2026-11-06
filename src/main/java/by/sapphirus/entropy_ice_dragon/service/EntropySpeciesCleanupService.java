package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.network.animation.StopAbilityAnimation;
import by.dragonsurvivalteam.dragonsurvival.network.magic.SyncStopCast;
import by.dragonsurvivalteam.dragonsurvival.network.sound.StopTickingSound;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyBalanceLawEffect;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIcePowerEffect;
import by.sapphirus.entropy_ice_dragon.event.LowEntropyResistanceEvent;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.network.PacketDistributor;

/** Discards species-owned state without triggering a rewind, delayed damage or a storm finale. */
public final class EntropySpeciesCleanupService {
  // Target effects (time stop/slow/acceleration, exile and entropy chaos) also affect non-dragons.
  // They deliberately do not belong to this list.
  private static final Set<Holder<MobEffect>> SPECIES_EFFECTS =
      Set.of(
          EIDEffects.ENTROPY_ICE_EFFECT,
          EIDEffects.ENTROPY_ICE_POWER_EFFECT,
          EIDEffects.ENTROPY_BALANCE_LAW_EFFECT,
          EIDEffects.ENTROPY_CHANGE_EFFECT,
          EIDEffects.PENALTY_EFFECT,
          EIDEffects.CORE_STABILITY_EFFECT,
          EIDEffects.CORE_STRAIN_EFFECT,
          EIDEffects.ORDER_ECHO_EFFECT,
          EIDEffects.CHAOS_PULSE_EFFECT,
          EIDEffects.RESIDUAL_SHELL_EFFECT,
          EIDEffects.THERMAL_SEAL_EFFECT,
          EIDEffects.ENTROPY_ICE_SCALE_EFFECT,
          EIDEffects.ENTROPY_REVERSE_SCALE_CAST_EFFECT,
          EIDEffects.ENTROPY_ICE_AVATAR_EFFECT,
          EIDEffects.ENTROPY_ICE_AVATAR_CAST_EFFECT,
          EIDEffects.TIMELINE_EFFECT,
          EIDEffects.ENTROPY_ICE_TIMELINE_CAST_EFFECT,
          EIDEffects.ENTROPY_ICE_STORM_EFFECT,
          EIDEffects.ENTROPY_RIFT_LEAP_CAST_EFFECT,
          EIDEffects.ENTROPY_ICE_AREA_CAST_EFFECT,
          EIDEffects.ENTROPY_REDUCTION_AREA_EFFECT,
          EIDEffects.ENTROPY_INCREASE_AREA_EFFECT,
          EIDEffects.ENTROPY_ICE_CONDENSATION_EFFECT,
          EIDEffects.ENTROPY_ORDER_MISSILE_EFFECT,
          EIDEffects.ENTROPY_ICE_REVIVAL_EFFECT,
          EIDEffects.ENTROPY_ICE_TENACITY_EFFECT,
          EIDEffects.MAGIC_RESISTANCE_EFFECT,
          EIDEffects.LOW_ENTROPY_RESISTANCE_EFFECT,
          EIDEffects.ENTROPY_TIME_EFFECT,
          EIDEffects.ENTROPY_EXILE_BREATH_CONTROL_EFFECT);
  private static final List<String> SPECIES_STATE_TAGS =
      List.of(
          "core_strain",
          "food_state",
          "last_entropy_extreme",
          "low_entropy_ice_progress",
          "low_entropy_fire_grace");
  private static final Set<UUID> CLEARING = new HashSet<>();

  private EntropySpeciesCleanupService() {}

  /** Called before DS replaces the old species/ability list, while the old cast is still known. */
  public static void onSpeciesExit(ServerPlayer player) {
    var magic = MagicData.getData(player);
    var casting = magic.getCurrentlyCasting();
    if (casting != null) {
      magic.stopCasting(player, casting, false);
      PacketDistributor.sendToPlayer(
          player,
          new SyncStopCast(player.getId(), Optional.empty()),
          new StopAbilityAnimation(player.getId()));
      PacketDistributor.sendToPlayersTrackingEntity(
          player,
          new StopTickingSound(casting.location().withSuffix(player.getStringUUID())),
          new StopAbilityAnimation(player.getId()));
    }
    clear(player);
  }

  /** Repairs saved leftovers or a species change that bypassed DS's normal setter. */
  public static boolean reconcile(ServerPlayer player) {
    if (PlayerUtil.playerIsEntropyIceDragon(player)) {
      return false;
    }
    if (hasSpeciesState(player)) {
      clear(player);
    }
    return true;
  }

  private static boolean hasSpeciesState(ServerPlayer player) {
    for (var effect : player.getActiveEffects()) {
      if (SPECIES_EFFECTS.contains(effect.getEffect())) {
        return true;
      }
    }
    for (var registered : EIDAttachments.ATTACHMENT_TYPES.getEntries()) {
      var type = registered.get();
      // Read-only entropy queries may materialize the harmless default, including legacy sync.
      if (type == EIDAttachments.ENTROPY.get()) {
        Double entropy = player.getExistingDataOrNull(EIDAttachments.ENTROPY);
        if (entropy != null && entropy != 0.0) {
          return true;
        }
      } else if (player.hasData(type)) {
        return true;
      }
    }
    for (String tag : SPECIES_STATE_TAGS) {
      if (player.getPersistentData().contains(Entropy_ice_dragon.MODID + ":" + tag)) {
        return true;
      }
    }
    return false;
  }

  private static void clear(ServerPlayer player) {
    if (!CLEARING.add(player.getUUID())) {
      return;
    }
    try {
      // These must precede all effect removal: their ordinary removal callbacks restore/settle.
      EntropyReverseScaleService.clearForSpeciesChange(player);
      EntropyIceAvatarService.clearForSpeciesChange(player);
      EntropyIceTimelineService.clearForSpeciesChange(player);
      EntropyIceStormService.clearState(player);
      EntropyChaosBreathService.stop(player);
      EntropyIceAreaService.stop(player);

      EntropyCoreService.clear(player);
      EntropyFoodService.clear(player);
      EntropyTransitionService.clear(player);
      EntropyIcePowerEffect.clearProgress(player);
      LowEntropyResistanceEvent.clearGrace(player);
      EntropyBalanceLawEffect.removeManaRegenerationModifier(player);
      for (Holder<MobEffect> effect : SPECIES_EFFECTS) {
        player.removeEffect(effect);
      }

      // EIDAttachments contains only the caster's own resources, snapshots, cooldowns and UI.
      // Target-side exile/time-stop state is stored separately and must survive a species change.
      for (var registered : EIDAttachments.ATTACHMENT_TYPES.getEntries()) {
        var type = registered.get();
        if (player.hasData(type)) {
          player.removeData(type);
        }
      }
      LegacyAttachmentSyncService.syncIfChanged(player);
    } finally {
      CLEARING.remove(player.getUUID());
    }
  }
}
