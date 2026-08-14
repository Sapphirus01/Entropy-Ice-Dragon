package by.sapphirus.entropy_ice_dragon.effect;

import by.dragonsurvivalteam.dragonsurvival.registry.DSAttributes;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class EntropyIceEffect extends MobEffect {

  public EntropyIceEffect(MobEffectCategory category, int color) {
    super(category, color);
    this.addAttributeModifier(
        Attributes.MAX_HEALTH,
        Entropy_ice_dragon.addonId("entropy_ice_max_health"),
        1.0,
        AttributeModifier.Operation.ADD_VALUE);
    this.addAttributeModifier(
        Attributes.ARMOR,
        Entropy_ice_dragon.addonId("entropy_ice_armor"),
        1.0,
        AttributeModifier.Operation.ADD_VALUE);
    this.addAttributeModifier(
        DSAttributes.MANA,
        Entropy_ice_dragon.addonId("entropy_ice_mana"),
        1.0,
        AttributeModifier.Operation.ADD_VALUE);
  }

  @Override
  public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
    if (!livingEntity.level().isClientSide) {
      EntropyIceStackService.normalizeStacks(livingEntity);
    }
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }
}
