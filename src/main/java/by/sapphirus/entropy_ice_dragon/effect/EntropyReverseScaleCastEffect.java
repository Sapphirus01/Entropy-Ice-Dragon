package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.service.EntropyReverseScaleService;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/** Thin Dragon Survival ability adapter for the entropy reverse scale state machine. */
public class EntropyReverseScaleCastEffect extends MobEffect {
  public EntropyReverseScaleCastEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public void applyInstantenousEffect(
      @Nullable Entity directSource,
      @Nullable Entity indirectSource,
      @NotNull LivingEntity target,
      int amplifier,
      double health) {
    if (target instanceof ServerPlayer player) {
      EntropyReverseScaleService.cast(player, amplifier);
    }
  }

  @Override
  public boolean isInstantenous() {
    return true;
  }
}
