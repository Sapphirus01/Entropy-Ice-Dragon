package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import lombok.extern.slf4j.Slf4j;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@Slf4j
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyChangeEvent {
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
}
