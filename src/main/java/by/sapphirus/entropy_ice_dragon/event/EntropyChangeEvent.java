package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@Slf4j
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyChangeEvent {
  private static final int WATER_COOLING_INTERVAL_TICKS = 20;
  private static final double WATER_ENTROPY_REDUCTION = 0.1;

  // 玩家重生时熵值归零
  @SubscribeEvent
  public static void onPlayerClone(PlayerEvent.Clone event) {
    if (!event.getEntity().level().isClientSide
        && event.isWasDeath()
        && event.getOriginal().hasData(EIDAttachments.ENTROPY)) {

      if (log.isDebugEnabled()) {
        log.debug(
            "Player {} died, resetting entropy to 0",
            event.getOriginal().getDisplayName().getString());
      }
      // ENTROPY is intentionally not copyOnDeath, so the new player starts from its default 0.
      // Writing it during Clone sends attachment updates before the client knows the new entity.
    }
  }

  @SubscribeEvent
  public static void onPlayerPostTick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer player)
        || player.tickCount % WATER_COOLING_INTERVAL_TICKS != 0
        || !player.isInWater()
        || PlayerUtil.playerIsNotEntropyIceDragon(player)) {
      return;
    }

    EntropyAttachmentHandler.subtractEntropy(player, WATER_ENTROPY_REDUCTION);
  }
}
