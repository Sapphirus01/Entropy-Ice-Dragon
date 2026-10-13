package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyCoreService;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyCoreEvent {
  private EntropyCoreEvent() {}

  @SubscribeEvent
  public static void onPlayerPostTick(PlayerTickEvent.Post event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      EntropyCoreService.tick(player);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerDeath(LivingDeathEvent event) {
    if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
      EntropyCoreService.clear(player);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerClone(PlayerEvent.Clone event) {
    if (!(event.getEntity() instanceof ServerPlayer clone)
        || !(event.getOriginal() instanceof ServerPlayer original)) {
      return;
    }
    if (event.isWasDeath()) {
      EntropyCoreService.clear(original);
      EntropyCoreService.clear(clone);
    } else {
      EntropyCoreService.copyForClone(original, clone);
    }
  }
}
