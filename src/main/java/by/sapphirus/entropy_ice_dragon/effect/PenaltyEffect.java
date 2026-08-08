package by.sapphirus.entropy_ice_dragon.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Registry-compatible shell; entropy erosion is applied only by {@link EntropyChangeEffect}. */
public class PenaltyEffect extends MobEffect {
  public PenaltyEffect(MobEffectCategory category, int color) {
    super(category, color);
  }
}
