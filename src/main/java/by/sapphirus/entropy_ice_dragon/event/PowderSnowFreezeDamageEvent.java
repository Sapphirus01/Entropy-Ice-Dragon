package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class PowderSnowFreezeDamageEvent {
  private PowderSnowFreezeDamageEvent() {}

  // Exile's HIGHEST isolation settles before this species-specific immunity.
  @SubscribeEvent(priority = EventPriority.HIGH)
  public static void onIncomingDamage(LivingIncomingDamageEvent event) {
    if (event.isCanceled()
        || event.getEntity().level().isClientSide
        || !(event.getEntity() instanceof Player player)
        || PlayerUtil.playerIsNotEntropyIceDragon(player)
        || !event.getSource().is(DamageTypes.FREEZE)
        || !(player.isInPowderSnow || player.wasInPowderSnow || player.isFullyFrozen())) {
      return;
    }

    event.setCanceled(true);
  }
}
