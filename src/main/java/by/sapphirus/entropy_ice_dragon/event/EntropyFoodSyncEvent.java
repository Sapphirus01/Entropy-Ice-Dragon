package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.network.EntropyBreathPhasePayload;
import by.sapphirus.entropy_ice_dragon.network.EntropyFoodSyncPayload;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyFoodSyncEvent {
  private static final Map<UUID, EntropyFoodSyncPayload> LAST_SENT = new HashMap<>();

  private EntropyFoodSyncEvent() {}

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onTick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) {
      return;
    }
    // Observe every tick so prepaid mana is available to client eligibility immediately after
    // eating.
    // Slow food values are quantized; unchanged snapshots do not generate a packet.
    var payload =
        new EntropyFoodSyncPayload(
            player.getId(),
            Math.rint(EntropyFoodService.remainingEntropy(player) * 10.0) / 10.0,
            (float) (Math.rint(EntropyFoodService.remainingMana(player) * 10.0) / 10.0),
            EntropyFoodService.storedMana(player),
            EntropyFoodService.breathLockTicks(player),
            EntropyFoodService.breathEntropy(player, 0.0));
    var previous = LAST_SENT.put(player.getUUID(), payload);
    if (!payload.equals(previous)) {
      PacketDistributor.sendToPlayer(player, payload);
    }
    if (previous == null
        || payload.breathTicks() != previous.breathTicks()
        || payload.breathEntropy() != previous.breathEntropy()) {
      PacketDistributor.sendToPlayersTrackingEntity(
          player,
          new EntropyBreathPhasePayload(
              player.getId(), payload.breathTicks(), payload.breathEntropy()));
    }
  }

  @SubscribeEvent
  public static void onTracking(PlayerEvent.StartTracking event) {
    if (event.getEntity() instanceof ServerPlayer observer
        && event.getTarget() instanceof ServerPlayer target) {
      PacketDistributor.sendToPlayer(
          observer,
          new EntropyBreathPhasePayload(
              target.getId(),
              EntropyFoodService.breathLockTicks(target),
              EntropyFoodService.breathEntropy(target, 0.0)));
    }
  }

  @SubscribeEvent
  public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
    LAST_SENT.remove(event.getEntity().getUUID());
  }

  @SubscribeEvent
  public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
    LAST_SENT.remove(event.getEntity().getUUID());
  }

  @SubscribeEvent
  public static void onClone(PlayerEvent.Clone event) {
    LAST_SENT.remove(event.getEntity().getUUID());
  }

  @SubscribeEvent
  public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
    LAST_SENT.remove(event.getEntity().getUUID());
  }

  @SubscribeEvent
  public static void onStopped(ServerStoppedEvent event) {
    LAST_SENT.clear();
  }
}
