package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/** Thin effect adapter; all authoritative state is owned by {@link ExileService}. */
public class ExileEffect extends MobEffect {
  public ExileEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    ExileService.ensureManaged(livingEntity);
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }

  @Override
  public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
    ExileService.onEffectStarted(livingEntity);
  }

  @Override
  public void onMobRemoved(
      @NotNull LivingEntity livingEntity,
      int amplifier,
      @NotNull Entity.RemovalReason removalReason) {
    if (removalReason.shouldDestroy()) {
      ExileService.onEntityDestroyed(livingEntity);
    }
  }
}
