package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceTenacityEvent {
  @SubscribeEvent(priority = EventPriority.LOW)
  public static void onDamage(LivingDamageEvent.Pre event) {
    if (!event.getEntity().level().isClientSide
        && event.getEntity() instanceof Player player
        && player.hasEffect(EIDEffects.ENTROPY_ICE_TENACITY_EFFECT)) {
      var damageTypeKey = event.getSource().typeHolder().unwrapKey();
      if ((damageTypeKey.isPresent()
              && damageTypeKey.get().equals(EIDDamageTypes.ENTROPY_ICE_AVATAR))
          || EIDDamageTypes.isCondensationChaosIcicle(event.getSource())) {
        return;
      }
      float currentDamage = event.getNewDamage();
      if (!(currentDamage > 0.0F)) {
        return;
      }

      if (currentDamage <= 3 * player.getScale()) {
        event.setNewDamage(0);
      } else if (currentDamage <= 9 * player.getScale()) {
        event.setNewDamage(3 * player.getScale());
      }
    }
  }
}
