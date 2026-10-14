package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyExperienceView;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIcePowerEffect;
import by.sapphirus.entropy_ice_dragon.network.EntropyExperienceSyncPayload;
import by.sapphirus.entropy_ice_dragon.service.EntropyCoreService;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAvatarService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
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

/** Synchronizes UI-only progress without broadcasting private state to other players. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyExperienceSyncEvent {
  private static final Map<UUID, EntropyExperienceSyncPayload> LAST_SENT = new HashMap<>();

  private EntropyExperienceSyncEvent() {}

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerTick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) {
      return;
    }
    EntropyExperienceView view =
        PlayerUtil.playerIsEntropyIceDragon(player)
            ? new EntropyExperienceView(
                Math.round(EntropyCoreService.getPressure(player) * 100.0) / 100.0,
                EntropyCoreService.getGraceTicks(player),
                EntropyIcePowerEffect.getProgress(player),
                Math.round(EntropyIceAvatarService.projectedSettlementDamage(player) * 10.0F)
                    / 10.0F)
            : EntropyExperienceView.EMPTY;
    var payload = new EntropyExperienceSyncPayload(player.getId(), view);
    if (!payload.equals(LAST_SENT.put(player.getUUID(), payload))) {
      PacketDistributor.sendToPlayer(player, payload);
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
  public static void onServerStopped(ServerStoppedEvent event) {
    LAST_SENT.clear();
  }
}
