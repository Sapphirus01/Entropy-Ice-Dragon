package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.service.EntropyRiftLeapService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/** Thin Dragon Survival ability adapter for entropy rift leap. */
public class EntropyRiftLeapCastEffect extends MobEffect {
  public EntropyRiftLeapCastEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
    if (livingEntity instanceof ServerPlayer player) {
      EntropyRiftLeapService.cast(player, amplifier);
    }
  }
}
