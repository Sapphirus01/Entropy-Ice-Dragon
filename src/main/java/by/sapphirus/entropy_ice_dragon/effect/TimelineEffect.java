package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.service.EntropyIceTimelineService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/** Thin control effect; all authoritative timeline behavior lives in the service. */
public class TimelineEffect extends MobEffect {
  public TimelineEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int ignoredAmplifier) {
    if (livingEntity instanceof ServerPlayer player) {
      return EntropyIceTimelineService.tick(player);
    }
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int ignoredDuration, int ignoredAmplifier) {
    return true;
  }

  @Override
  public void onEffectStarted(@NotNull LivingEntity livingEntity, int ignoredAmplifier) {
    if (livingEntity instanceof ServerPlayer player) {
      EntropyIceTimelineService.onControlEffectStarted(player);
    }
  }
}
