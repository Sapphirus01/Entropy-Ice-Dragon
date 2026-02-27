package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIceAvatarEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceAvatarEvent {
    // 倘若有多个玩家，那么每一个玩家的damage是单独计算的还是只有一个统一的damage（？）
    private static float damage;
    private static DamageSource damageSource;
    // “熵冰化身”结束时造成伤害标签
    private static boolean onHurt = false;

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity livingEntity = event.getEntity();
        damageSource = event.getSource();
        // 存储原始伤害，并取消此次伤害
        if (livingEntity.hasEffect(EIDEffects.ENTROPYICEAVATAR_EFFECT) && !onHurt) {
            damage += event.getOriginalDamage();
            event.setNewDamage(0);
        }
    }
    // 为了避免damage混用，把伤害事件和移除效果事件写在一个类里
    @SubscribeEvent
    public static void Remove(MobEffectEvent.Remove event) {
        MobEffectInstance mobEffectInstance = event.getEffectInstance();
        if (mobEffectInstance.getEffect().value() instanceof EntropyIceAvatarEffect) {
            onHurt = true;
            event.getEntity().hurt(damageSource,damage*(1-(mobEffectInstance.getAmplifier()+1)*0.15f));
            event.getEntity().sendSystemMessage(Component.literal(String.valueOf(damage)));
            damage = 0;
            onHurt = false;
            event.getEntity().sendSystemMessage(Component.literal(String.valueOf(damage)));
        }
    }

    @SubscribeEvent
    public static void Expired(MobEffectEvent.Expired event) {
        MobEffectInstance mobEffectInstance = event.getEffectInstance();
        if (mobEffectInstance.getEffect().value() instanceof EntropyIceAvatarEffect) {
            onHurt = true;
            event.getEntity().hurt(damageSource,damage*(1-(mobEffectInstance.getAmplifier()+1)*0.15f));
            event.getEntity().sendSystemMessage(Component.literal(String.valueOf(damage)));
            damage = 0;
            onHurt = false;
            event.getEntity().sendSystemMessage(Component.literal(String.valueOf(damage)));
        }
    }
}
