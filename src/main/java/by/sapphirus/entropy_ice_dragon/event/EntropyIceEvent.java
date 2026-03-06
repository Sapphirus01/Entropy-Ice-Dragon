package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import java.util.Optional;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceEvent {
  @SubscribeEvent
  public static void onAttack(LivingDamageEvent.Pre event) {
    if (event.getSource().getEntity() instanceof LivingEntity livingAttacker
        && livingAttacker.hasEffect(EIDEffects.ENTROPYICE_EFFECT)) {
      Optional.ofNullable(livingAttacker.getEffect(EIDEffects.ENTROPYICE_EFFECT))
          .map(MobEffectInstance::getAmplifier)
          .map(amplifier -> amplifier + 1)
          .ifPresent(
              amplifier -> {
                float damage = event.getOriginalDamage();
                event.setNewDamage(damage * (1 + amplifier * 0.05f));
              });
    }
  }
}
