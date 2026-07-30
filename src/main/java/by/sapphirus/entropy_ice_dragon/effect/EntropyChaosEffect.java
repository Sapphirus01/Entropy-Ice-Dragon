package by.sapphirus.entropy_ice_dragon.effect;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class EntropyChaosEffect extends MobEffect {
  public EntropyChaosEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
    float maxHealth = livingEntity.getMaxHealth();
    Holder<DamageType> entropyChaosDamageTypeHolder =
        livingEntity
            .level()
            .registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE)
            .getHolderOrThrow(DamageTypes.FELL_OUT_OF_WORLD);
    DamageSource entropyChaosDamageSource = new DamageSource(entropyChaosDamageTypeHolder);
    if (maxHealth < 100) {
      float damage = (float) (2 * Math.pow(2, amplifier));
      livingEntity.hurt(entropyChaosDamageSource, damage);
    } else {
      float damage = (float) (0.02 * Math.pow(2, amplifier) * maxHealth);
      livingEntity.hurt(entropyChaosDamageSource, damage);
    }
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return duration % 20 == 0;
  }
}
