package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAreaService;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Short-lived target buff refreshed by an entropy-increase area. */
public class TimeAccelerationEffect extends MobEffect {
  public TimeAccelerationEffect(MobEffectCategory category, int color) {
    super(category, color);
    addAttributeModifier(
        Attributes.MOVEMENT_SPEED,
        Entropy_ice_dragon.addonId("time_acceleration_movement_speed"),
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
        EntropyIceAreaService::timeAccelerationSpeedModifier);
    addAttributeModifier(
        Attributes.ATTACK_SPEED,
        Entropy_ice_dragon.addonId("time_acceleration_attack_speed"),
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
        EntropyIceAreaService::timeAccelerationSpeedModifier);
    addAttributeModifier(
        Attributes.ARMOR,
        Entropy_ice_dragon.addonId("time_acceleration_armor"),
        AttributeModifier.Operation.ADD_VALUE,
        EntropyIceAreaService::timeAccelerationArmorModifier);
    addAttributeModifier(
        Attributes.ARMOR_TOUGHNESS,
        Entropy_ice_dragon.addonId("time_acceleration_armor_toughness"),
        AttributeModifier.Operation.ADD_VALUE,
        EntropyIceAreaService::timeAccelerationToughnessModifier);
  }
}
