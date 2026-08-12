package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.service.EntropyIceTimelineService;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/** Instant Dragon Survival adapter for the server-authoritative timeline cast transaction. */
public final class EntropyIceTimelineCastEffect extends MobEffect {
  public EntropyIceTimelineCastEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public void applyInstantenousEffect(
      @Nullable Entity directSource,
      @Nullable Entity indirectSource,
      @NotNull LivingEntity target,
      int ignoredAmplifier,
      double ignoredHealth) {
    if (target instanceof ServerPlayer player) {
      EntropyIceTimelineService.cast(player);
    }
  }

  @Override
  public boolean isInstantenous() {
    return true;
  }
}
