package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Grants one entropy-ice stack per 400 accumulated ticks below 4 entropy. */
public class EntropyIcePowerEffect extends MobEffect {
  public static final double STACK_ENTROPY_THRESHOLD = 4.0;
  private static final int STACK_INTERVAL_TICKS = 400;
  private static final String PROGRESS_TAG = Entropy_ice_dragon.MODID + ":low_entropy_ice_progress";

  public EntropyIcePowerEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
    if (livingEntity.level().isClientSide) {
      return true;
    }
    if (!(livingEntity instanceof Player player)) {
      return false;
    }
    if (!player.isAlive() || PlayerUtil.playerIsNotEntropyIceDragon(player)) {
      clearProgress(player);
      return false;
    }
    double entropy = EntropyAttachmentHandler.getEntropy(player);
    int stacks = EntropyIceStackService.getStacks(player);
    if (player.isSpectator()
        || !Double.isFinite(entropy)
        || entropy >= STACK_ENTROPY_THRESHOLD
        || stacks >= EntropyIceStackService.getMaximumStacks()) {
      return true;
    }

    int progress = getProgress(player) + (player.hasEffect(EIDEffects.ORDER_ECHO_EFFECT) ? 2 : 1);
    if (progress >= STACK_INTERVAL_TICKS) {
      EntropyIceStackService.addStacks(player, 1);
      if (EntropyIceStackService.getStacks(player) > stacks) {
        player.getPersistentData().putInt(PROGRESS_TAG, progress - STACK_INTERVAL_TICKS);
      }
    } else {
      player.getPersistentData().putInt(PROGRESS_TAG, progress);
    }
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }

  public static int getProgress(Player player) {
    return Math.clamp(player.getPersistentData().getInt(PROGRESS_TAG), 0, STACK_INTERVAL_TICKS - 1);
  }

  public static void clearProgress(Player player) {
    player.getPersistentData().remove(PROGRESS_TAG);
  }

  public static void copyProgress(Player original, Player clone) {
    if (!clone.level().isClientSide) {
      clone.getPersistentData().putInt(PROGRESS_TAG, getProgress(original));
    }
  }

  /** Installs only the server-provided HUD mirror; clients never advance crystallization. */
  public static void setClientProgress(Player player, int progress) {
    if (player.level().isClientSide) {
      player
          .getPersistentData()
          .putInt(PROGRESS_TAG, Math.clamp(progress, 0, STACK_INTERVAL_TICKS - 1));
    }
  }
}
