package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyChaosBreathService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyChaosBreathLifecycleEvent {
  private EntropyChaosBreathLifecycleEvent() {}

  @SubscribeEvent
  public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
    cleanup(event.getEntity());
  }

  @SubscribeEvent
  public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
    cleanup(event.getEntity());
  }

  @SubscribeEvent
  public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
    cleanup(event.getEntity());
  }

  @SubscribeEvent
  public static void onPlayerClone(PlayerEvent.Clone event) {
    cleanup(event.getOriginal());
    cleanup(event.getEntity());
  }

  @SubscribeEvent
  public static void onPlayerDeath(LivingDeathEvent event) {
    cleanup(event.getEntity());
  }

  private static void cleanup(Entity entity) {
    if (entity instanceof ServerPlayer player) {
      EntropyChaosBreathService.stop(player);
      player.removeEffect(EIDEffects.ENTROPY_TIME_EFFECT);
    }
  }
}
