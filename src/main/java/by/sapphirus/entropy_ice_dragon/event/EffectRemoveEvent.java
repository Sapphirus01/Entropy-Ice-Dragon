package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIceAvatarEffect;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIceScaleEffect;
import by.sapphirus.entropy_ice_dragon.effect.ExileEffect;
import by.sapphirus.entropy_ice_dragon.effect.TimeStopEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

// 关键注解：告诉NeoForge这个类需要订阅事件
// modid：你的模组ID
// bus：事件总线类型，GAME总线用于游戏逻辑相关事件
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)

public class EffectRemoveEvent {
    // 关键注解：标记这是一个事件处理方法
    @SubscribeEvent
    public static void Expired(MobEffectEvent.Expired event) {
        MobEffectInstance mobEffectInstance = event.getEffectInstance();
        if (mobEffectInstance != null) {
            onEffectExpired(event.getEntity(),mobEffectInstance);
        }
    }

    @SubscribeEvent
    public static void Remove(MobEffectEvent.Remove event) {
        MobEffectInstance mobEffectInstance = event.getEffectInstance();
        if (mobEffectInstance != null) {
            onEffectExpired(event.getEntity(),mobEffectInstance);
        }
    }

    public static void onEffectExpired(LivingEntity livingEntity, MobEffectInstance mobEffectInstance) {
        // 移除“时停”时执行
        if (mobEffectInstance.getEffect().value() instanceof TimeStopEffect) {
            TimeStopEffect.onEffectExpired(livingEntity, mobEffectInstance.getAmplifier());
        }
        // 移除“熵冰鳞”时执行
        if (mobEffectInstance.getEffect().value() instanceof EntropyIceScaleEffect) {
            EntropyIceScaleEffect.onEffectExpired(livingEntity, mobEffectInstance.getAmplifier());
        }
        // 移除“放逐”时执行
        if (mobEffectInstance.getEffect().value() instanceof ExileEffect) {
            ExileEffect.onEffectExpired(livingEntity, mobEffectInstance.getAmplifier());
        }
        // 移除“熵冰化身”时执行
        if (mobEffectInstance.getEffect().value() instanceof EntropyIceAvatarEffect) {
            EntropyIceAvatarEffect.onEffectExpired(livingEntity, mobEffectInstance.getAmplifier());
        }
    }
}

