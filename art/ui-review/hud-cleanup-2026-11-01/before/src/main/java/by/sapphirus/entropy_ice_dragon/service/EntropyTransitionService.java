package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

/** Remembers the last extreme reached so hovering around a boundary cannot farm rewards. */
public final class EntropyTransitionService {
  private static final String LAST_EXTREME = Entropy_ice_dragon.MODID + ":last_entropy_extreme";
  private static final int LOW = 1;
  private static final int HIGH = 2;

  private EntropyTransitionService() {}

  public static void tick(Player player) {
    if (player.level().isClientSide) {
      return;
    }
    if (!player.isAlive() || PlayerUtil.playerIsNotEntropyIceDragon(player)) {
      clear(player);
      return;
    }
    if (player.isSpectator()) {
      return;
    }
    double entropy = EntropyAttachmentHandler.getEntropy(player);
    int extreme = entropy <= 5.0 ? LOW : entropy >= 14.0 ? HIGH : 0;
    if (!player.getPersistentData().contains(LAST_EXTREME)) {
      player.getPersistentData().putInt(LAST_EXTREME, extreme);
      return;
    }
    int previous = player.getPersistentData().getInt(LAST_EXTREME);
    if (extreme == 0 || extreme == previous) {
      return;
    }
    player.getPersistentData().putInt(LAST_EXTREME, extreme);
    if (previous != LOW && previous != HIGH) {
      return;
    }
    if (extreme == LOW) {
      player.addEffect(new MobEffectInstance(EIDEffects.ORDER_ECHO_EFFECT, 160, 0));
      player.displayClientMessage(
          Component.translatable("message.entropy_ice_dragon.order_echo"), true);
    } else {
      player.addEffect(new MobEffectInstance(EIDEffects.CHAOS_PULSE_EFFECT, 200, 0));
      player.displayClientMessage(
          Component.translatable("message.entropy_ice_dragon.chaos_pulse"), true);
    }
  }

  /** Rewinding entropy updates observation without issuing a second meal or transition reward. */
  public static void observeWithoutReward(Player player) {
    double entropy = EntropyAttachmentHandler.getEntropy(player);
    if (entropy <= 5.0 || entropy >= 14.0) {
      player.getPersistentData().putInt(LAST_EXTREME, entropy <= 5.0 ? LOW : HIGH);
    }
  }

  public static void leaveShell(Player player, int consumedStacks) {
    if (!player.level().isClientSide
        && consumedStacks > 0
        && player.isAlive()
        && PlayerUtil.playerIsEntropyIceDragon(player)) {
      player.addEffect(new MobEffectInstance(EIDEffects.RESIDUAL_SHELL_EFFECT, 60, 0));
    }
  }

  public static double defensiveMultiplier(Player player) {
    double protection = 0.0;
    var echo = player.getEffect(EIDEffects.ORDER_ECHO_EFFECT);
    if (echo != null) {
      protection = 0.20 * Math.clamp(echo.getDuration() / 20.0, 0.0, 1.0);
    }
    var shell = player.getEffect(EIDEffects.RESIDUAL_SHELL_EFFECT);
    if (shell != null) {
      protection = Math.max(protection, 0.15 * Math.clamp(shell.getDuration() / 20.0, 0.0, 1.0));
    }
    return 1.0 - protection;
  }

  public static void clear(Player player) {
    player.getPersistentData().remove(LAST_EXTREME);
    player.removeEffect(EIDEffects.ORDER_ECHO_EFFECT);
    player.removeEffect(EIDEffects.CHAOS_PULSE_EFFECT);
    player.removeEffect(EIDEffects.RESIDUAL_SHELL_EFFECT);
  }

  public static void copy(Player original, Player clone) {
    if (original.getPersistentData().contains(LAST_EXTREME)) {
      clone
          .getPersistentData()
          .putInt(LAST_EXTREME, original.getPersistentData().getInt(LAST_EXTREME));
    }
  }
}
