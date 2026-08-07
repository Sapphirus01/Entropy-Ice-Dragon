package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attribute.EIDAttributes;
import java.util.Optional;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;

public class PenaltyEffect extends MobEffect {
  public PenaltyEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
    return Optional.ofNullable(livingEntity.getData(EIDAttachments.ENTROPY))
        .filter(entropy -> entropy > 12)
        .map(ignored -> applyPenalty(livingEntity))
        .orElse(false);
  }

  private boolean applyPenalty(LivingEntity livingEntity) {
    livingEntity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 2, 0, false, false, false));
    livingEntity.addEffect(
        new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 2, 0, false, false, false));
    livingEntity.addEffect(new MobEffectInstance(MobEffects.WITHER, 2, 0, false, false, false));
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return duration % 10 == 0;
  }
}
