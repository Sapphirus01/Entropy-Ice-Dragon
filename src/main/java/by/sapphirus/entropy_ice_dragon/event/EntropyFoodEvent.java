package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyFoodEvent {
  private EntropyFoodEvent() {}

  @SubscribeEvent
  public static void onPostTick(PlayerTickEvent.Post event) {
    EntropyFoodService.tick(event.getEntity());
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onClone(PlayerEvent.Clone event) {
    if (event.getEntity().level().isClientSide) {
      return;
    }
    if (event.isWasDeath()) {
      EntropyFoodService.clear(event.getOriginal());
      EntropyFoodService.clear(event.getEntity());
    } else {
      EntropyFoodService.copy(event.getOriginal(), event.getEntity());
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onDeath(LivingDeathEvent event) {
    if (!event.isCanceled()
        && !event.getEntity().level().isClientSide
        && event.getEntity() instanceof Player player) {
      EntropyFoodService.clear(player);
    }
  }
}
