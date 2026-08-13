package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Removes post-hit invulnerability only for condensation icicle damage. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyIcicleDamageEvent {
  private EntropyIcicleDamageEvent() {}

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onIncomingDamage(LivingIncomingDamageEvent event) {
    if (event.getEntity().level().isClientSide) {
      return;
    }
    if (event.getSource().is(EIDDamageTypes.ENTROPY_ICICLE_CONDENSATION_NORMAL)
        || event.getSource().is(EIDDamageTypes.ENTROPY_ICICLE_CONDENSATION_CHAOS)) {
      event.setInvulnerabilityTicks(0);
    }
  }
}
