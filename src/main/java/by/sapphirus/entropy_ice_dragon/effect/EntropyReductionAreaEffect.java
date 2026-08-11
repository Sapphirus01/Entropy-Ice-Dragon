package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.service.EntropyIceAreaService;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

/** Synchronized long-lived controller for the entropy-reduction area. */
public class EntropyReductionAreaEffect extends MobEffect {
  public EntropyReductionAreaEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    return livingEntity instanceof Player player
        && EntropyIceAreaService.tick(player, EntropyIceAreaService.Mode.REDUCTION, amplifier);
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }
}
