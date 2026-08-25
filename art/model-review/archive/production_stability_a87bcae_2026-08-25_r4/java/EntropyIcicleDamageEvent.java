package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Lets every entropy-icicle projectile in the same volley damage the target independently. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyIcicleDamageEvent {
  private EntropyIcicleDamageEvent() {}

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onIncomingDamage(LivingIncomingDamageEvent event) {
    if (event.getEntity().level().isClientSide) {
      return;
    }
    if (event.getSource().getDirectEntity() instanceof EntropyIcicleEntity) {
      event.setInvulnerabilityTicks(0);
    }
  }
}
