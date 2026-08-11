package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAreaService;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;

/** Short-lived target debuff refreshed by an entropy-reduction area. */
public class TimeSlowEffect extends MobEffect {
  private static final ResourceLocation LEGACY_MODIFIER_ID =
      Entropy_ice_dragon.addonId("time_slow");
  private static final List<Holder<Attribute>> LEGACY_ATTRIBUTES =
      List.of(
          Attributes.MOVEMENT_SPEED,
          Attributes.JUMP_STRENGTH,
          Attributes.ATTACK_SPEED,
          Attributes.BLOCK_BREAK_SPEED,
          Attributes.SNEAKING_SPEED,
          Attributes.SUBMERGED_MINING_SPEED);

  public TimeSlowEffect(MobEffectCategory category, int color) {
    super(category, color);
    addAttributeModifier(
        Attributes.MOVEMENT_SPEED,
        Entropy_ice_dragon.addonId("time_slow_movement_speed"),
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
        EntropyIceAreaService::timeSlowSpeedModifier);
    addAttributeModifier(
        Attributes.ATTACK_SPEED,
        Entropy_ice_dragon.addonId("time_slow_attack_speed"),
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
        EntropyIceAreaService::timeSlowSpeedModifier);
    addAttributeModifier(
        Attributes.ARMOR,
        Entropy_ice_dragon.addonId("time_slow_armor"),
        AttributeModifier.Operation.ADD_VALUE,
        EntropyIceAreaService::timeSlowArmorModifier);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
    // Old releases persisted this modifier on six unrelated attributes. Loaded legacy effects do
    // not invoke onEffectStarted, so remove it from the live attribute map during the short tick.
    for (Holder<Attribute> attribute : LEGACY_ATTRIBUTES) {
      AttributeInstance instance = entity.getAttribute(attribute);
      if (instance != null) {
        instance.removeModifier(LEGACY_MODIFIER_ID);
      }
    }
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }
}
