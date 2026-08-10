package by.sapphirus.entropy_ice_dragon.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Legacy registry ID retained for old saves; new breath damage is caster-controlled. */
public class EntropyChaosEffect extends MobEffect {
  public EntropyChaosEffect(MobEffectCategory category, int color) {
    super(category, color);
  }
}
