package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

public class ExileEffect extends MobEffect {
    // 静态是共用一个变量，实例化相当于每个实例化对象都有一个变量
    // private Vec3 pos;

    // 注册
    public ExileEffect(MobEffectCategory category, int color) {
        super(category,color);
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
        if (livingEntity instanceof Mob mob) {
            // 设置位置，避免重复受到吐息影响
            // mob.setPos(pos.x,pos.y+50,pos.z);
            mob.setInvisible(true);
        }

        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void onEffectStarted(LivingEntity livingEntity, int amplifier) {
        if (livingEntity instanceof Mob mob){
            // 获取位置
            // pos = new Vec3(mob.position().toVector3f());

            // 关闭ai、移动、重力，隐形
            mob.setNoAi(true);
            mob.setDeltaMovement(Vec3.ZERO);
            mob.setInvisible(true);
            mob.setNoGravity(true);
        }

    }

    // “放逐”效果结束
    public void onEffectExpired(LivingEntity livingEntity, int amplifier) {
        livingEntity.setInvisible(false);

        if (livingEntity instanceof Mob mob) {
            // 打开ai、移动、重力，显形
            // mob.setPos(this.pos);
            mob.setNoAi(false);
            mob.setInvisible(false);
            mob.setNoGravity(false);
        }
    }

}