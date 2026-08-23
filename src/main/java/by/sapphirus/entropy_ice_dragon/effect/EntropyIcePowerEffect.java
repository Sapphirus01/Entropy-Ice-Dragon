package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Grants one entropy-ice stack every 20 seconds while an entropy ice dragon is below 4 entropy. */
public class EntropyIcePowerEffect extends MobEffect {
  private static final double STACK_ENTROPY_THRESHOLD = 4.0;
  private static final int STACK_INTERVAL_TICKS = 400;

  public EntropyIcePowerEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
    if (livingEntity.level().isClientSide
        || !(livingEntity instanceof Player player)
        || PlayerUtil.playerIsNotEntropyIceDragon(player)) {
      return false;
    }

    if (player.tickCount > 0
        && player.tickCount % STACK_INTERVAL_TICKS == 0
        && EntropyAttachmentHandler.getEntropy(player) < STACK_ENTROPY_THRESHOLD) {
      EntropyIceStackService.addStacks(player, 1);
    }
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }
}
