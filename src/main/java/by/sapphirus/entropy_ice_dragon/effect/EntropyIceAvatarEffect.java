package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.event.EntropyIceAvatarEvent;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public class EntropyIceAvatarEffect extends MobEffect {
    int level;
    public EntropyIceAvatarEffect(MobEffectCategory category, int color) {
        super(category,color);
    }

    @Override
    public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
        MobEffectInstance entropyice = livingEntity.getEffect(EIDEffects.ENTROPYICE_EFFECT);
        // 如果熵冰效果实例不为空则获得其等级，否则等级为1
        if (entropyice != null) {
            level = entropyice.getAmplifier();
        }else {
            level = 1;
        }
        // 给予熵冰效果
        livingEntity.addEffect(new MobEffectInstance(EIDEffects.ENTROPYICE_EFFECT,-1,level));

        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration,int amplifier) {
        return duration % 100 - ((amplifier-1) * 20) == 0;
    }

    public static void onEffectExpired(LivingEntity livingEntity,int amplifier) {
        livingEntity.hurt(EntropyIceAvatarEvent.damageSource,EntropyIceAvatarEvent.damage*(1-amplifier*0.15f));
    }
}
