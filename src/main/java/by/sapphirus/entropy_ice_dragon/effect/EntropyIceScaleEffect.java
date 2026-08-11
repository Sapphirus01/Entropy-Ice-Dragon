package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Thin persistent controller; snapshot and display lifecycle belong to the service layer. */
public class EntropyIceScaleEffect extends MobEffect {
  private static final int MAX_ABILITY_AMPLIFIER = 3;

  public EntropyIceScaleEffect(MobEffectCategory category, int color) {
    super(category, color);
    this.addAttributeModifier(
        Attributes.ARMOR,
        Entropy_ice_dragon.addonId("entropy_ice_scale_armor"),
        AttributeModifier.Operation.ADD_VALUE,
        amplifier -> Math.scalb(2.0, Math.clamp(amplifier, 0, MAX_ABILITY_AMPLIFIER)));
    this.addAttributeModifier(
        Attributes.ARMOR_TOUGHNESS,
        Entropy_ice_dragon.addonId("entropy_ice_scale_toughness"),
        AttributeModifier.Operation.ADD_VALUE,
        amplifier -> Math.scalb(1.0, Math.clamp(amplifier, 0, MAX_ABILITY_AMPLIFIER)));
  }
}
