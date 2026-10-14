package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyCoreStrainEffect;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

/** Server-owned core pressure; the short effect is a synchronized view of this state. */
public final class EntropyCoreService {
  public static final int GRACE_DURATION_TICKS = 60;
  private static final String STATE_TAG = Entropy_ice_dragon.MODID + ":core_strain";
  private static final String PRESSURE_TAG = "pressure";
  private static final String GRACE_TAG = "grace_ticks";
  private static final double PRESSURE_GAIN_PER_TICK = 1.0 / 200.0;
  private static final double PRESSURE_RECOVERY_PER_TICK = 1.0 / 60.0;
  private static final int EFFECT_DURATION_TICKS = 30;
  private static final int EFFECT_REFRESH_TICKS = 10;
  private static final ThreadLocal<UUID> DAMAGE_PLAYER = new ThreadLocal<>();

  private EntropyCoreService() {}

  public static void tick(ServerPlayer player) {
    if (!isActive(player)) {
      clear(player);
      return;
    }
    if (player.hasEffect(EIDEffects.CORE_STABILITY_EFFECT)) {
      stabilize(player);
      return;
    }

    double pressure = getPressure(player);
    int graceTicks = getGraceTicks(player);
    double threshold = EntropyAttachmentHandler.getCoreThreshold(player);
    double entropy = EntropyAttachmentHandler.getEntropy(player);
    if (entropy > threshold) {
      if (graceTicks < GRACE_DURATION_TICKS) {
        graceTicks++;
      } else {
        double excess = (entropy - threshold) / (EntropyAttachmentHandler.MAX_ENTROPY - threshold);
        pressure = Math.min(1.0, pressure + excess * PRESSURE_GAIN_PER_TICK);
      }
    } else {
      graceTicks = 0;
      pressure = Math.max(0.0, pressure - PRESSURE_RECOVERY_PER_TICK);
    }

    if (pressure == 0.0 && graceTicks == 0) {
      clear(player);
      return;
    }
    CompoundTag state = player.getPersistentData().getCompound(STATE_TAG);
    state.putDouble(PRESSURE_TAG, pressure);
    state.putInt(GRACE_TAG, graceTicks);
    player.getPersistentData().put(STATE_TAG, state);
    refreshEffect(player, pressure);
    if (pressure > 0.0 && player.hasEffect(EIDEffects.CORE_STRAIN_EFFECT)) {
      EntropyCoreStrainEffect.updateModifiers(player, pressure);
    }
  }

  /** Normalized pressure in [0, 1], read from the server player's persistent state. */
  public static double getPressure(Player player) {
    double pressure = player.getPersistentData().getCompound(STATE_TAG).getDouble(PRESSURE_TAG);
    return Double.isFinite(pressure) ? Math.clamp(pressure, 0.0, 1.0) : 0.0;
  }

  /** Elapsed ticks in the current 60-tick grace period, capped at 60 after it ends. */
  public static int getGraceTicks(Player player) {
    return Math.clamp(
        player.getPersistentData().getCompound(STATE_TAG).getInt(GRACE_TAG),
        0,
        GRACE_DURATION_TICKS);
  }

  public static void clear(Player player) {
    if (player.level().isClientSide) {
      return;
    }
    player.getPersistentData().remove(STATE_TAG);
    player.removeEffect(EIDEffects.CORE_STRAIN_EFFECT);
    // Also remove orphaned modifiers from an interrupted save/load or an old restored snapshot.
    EntropyCoreStrainEffect.clearModifiers(player);
  }

  /** Suppression starts with a clean grace period when the stability effect expires. */
  public static void stabilize(Player player) {
    clear(player);
  }

  public static void copyForClone(Player original, Player clone) {
    if (clone.level().isClientSide) {
      return;
    }
    CompoundTag state = original.getPersistentData().getCompound(STATE_TAG).copy();
    boolean hasState = original.getPersistentData().contains(STATE_TAG, Tag.TAG_COMPOUND);
    clear(clone);
    if (hasState) {
      clone.getPersistentData().put(STATE_TAG, state);
    }
  }

  public static boolean isActive(Player player) {
    return player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && DragonStateProvider.isDragon(player)
        && PlayerUtil.playerIsEntropyIceDragon(player)
        && player.hasEffect(EIDEffects.ENTROPY_CHANGE_EFFECT);
  }

  /** Only species-owned passive defenses should skip this narrowly scoped damage call. */
  public static boolean isApplyingDamage(Player player) {
    return player.getUUID().equals(DAMAGE_PLAYER.get());
  }

  public static void applyStrainDamage(ServerPlayer player) {
    if (!isActive(player)
        || player.hasEffect(EIDEffects.CORE_STABILITY_EFFECT)
        || getPressure(player) < 2.0 / 3.0
        || player.tickCount % 40 != 0) {
      return;
    }
    UUID previous = DAMAGE_PLAYER.get();
    DAMAGE_PLAYER.set(player.getUUID());
    try {
      player.hurt(player.damageSources().wither(), 1.0F);
    } finally {
      if (previous == null) {
        DAMAGE_PLAYER.remove();
      } else {
        DAMAGE_PLAYER.set(previous);
      }
    }
  }

  private static void refreshEffect(ServerPlayer player, double pressure) {
    if (pressure <= 0.0) {
      player.removeEffect(EIDEffects.CORE_STRAIN_EFFECT);
      EntropyCoreStrainEffect.clearModifiers(player);
      return;
    }
    int amplifier = Math.min(2, (int) (pressure * 3.0));
    MobEffectInstance current = player.getEffect(EIDEffects.CORE_STRAIN_EFFECT);
    if (current != null
        && current.getAmplifier() == amplifier
        && current.getDuration() > EFFECT_DURATION_TICKS - EFFECT_REFRESH_TICKS) {
      return;
    }
    MobEffectInstance updated =
        new MobEffectInstance(
            EIDEffects.CORE_STRAIN_EFFECT, EFFECT_DURATION_TICKS, amplifier, false, false, true);
    if (current == null) {
      player.addEffect(updated);
    } else {
      // addEffect keeps a stronger old amplifier hidden; replace it to support recovery
      // immediately.
      player.forceAddEffect(updated, null);
    }
  }
}
