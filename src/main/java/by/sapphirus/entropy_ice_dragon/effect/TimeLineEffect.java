package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import static by.sapphirus.entropy_ice_dragon.utils.EntityUtil.getPlayerFromLivingEntity;
import static by.sapphirus.entropy_ice_dragon.utils.EntityUtil.livingEntityIsNotPlayer;

public class TimeLineEffect extends MobEffect {
    public TimeLineEffect(MobEffectCategory category, int color) {
        super(category,color);
    }

    @Override
    public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
        if (livingEntityIsNotPlayer(livingEntity)) {
            return;
        }
        Player player = getPlayerFromLivingEntity(livingEntity);
        // 从玩家身上的“熵冰”效果获取等级
        MobEffectInstance entropy_ice = player.getEffect(EIDEffects.ENTROPYICE_EFFECT);
        if (entropy_ice != null) {
            player.setData(EIDAttachments.ENTROPYICE_LEVEL, entropy_ice.getAmplifier()+1);
        }else {
            player.setData(EIDAttachments.ENTROPYICE_LEVEL, 0);
        }
        // 清除“熵冰”效果
        player.removeEffect(EIDEffects.ENTROPYICE_EFFECT);
    }
}
