package by.sapphirus.entropy_ice_dragon.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Visible marker effect used by foods that temporarily suppress species drawbacks. */
public class FoodProtectionEffect extends MobEffect {
  public FoodProtectionEffect(MobEffectCategory category, int color) {
    super(category, color);
  }
}
