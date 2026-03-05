package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIceEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceEvent {
    @SubscribeEvent
    public static void onAttack(LivingDamageEvent.Pre event) {
        Entity entity = event.getSource().getEntity();
        if (entity instanceof LivingEntity livingEntity) {
            if (livingEntity.hasEffect(EIDEffects.ENTROPYICE_EFFECT)) {
                MobEffectInstance entropy_ice = livingEntity.getEffect(EIDEffects.ENTROPYICE_EFFECT);
                int amplifier = entropy_ice.getAmplifier()+1;
                float damage = event.getOriginalDamage();
                event.setNewDamage(damage*(1+amplifier*0.05f));
            }
        }
    }
}
