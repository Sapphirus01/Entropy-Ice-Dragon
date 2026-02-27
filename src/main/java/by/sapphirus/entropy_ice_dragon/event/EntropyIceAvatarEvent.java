package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceAvatarEvent {
    public static float damage;
    public static DamageSource damageSource;

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity livingEntity = event.getEntity();
        damageSource = event.getSource();
        // 存储原始伤害，并取消此次伤害
        if (livingEntity.hasEffect(EIDEffects.ENTROPYICEAVATAR_EFFECT)) {
            damage += event.getOriginalDamage();
            event.setNewDamage(0);
        }
    }
}
