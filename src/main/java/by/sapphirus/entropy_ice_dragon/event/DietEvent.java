package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.utils.EventUtil;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;

@Slf4j
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class DietEvent {
  private static final Map<String, Integer> foodEntropyMap =
      Map.of(
          "minecraft:ice", -1,
          "minecraft:packed_ice", -2,
          "minecraft:blue_ice", -4,
          "minecraft:snow", -1,
          "minecraft:snow_block", -2);

  @SubscribeEvent
  public static void onItemUseFinish(Finish event) {
    if (EventUtil.entityEvenNotHasPlayer(event)) {
      return;
    }

    var player = EventUtil.getPlayerFromEntityEvent(event);
    if (player.level().isClientSide || PlayerUtil.playerIsNotEntropyIceDragon(player)) {
      return;
    }

    var itemId = BuiltInRegistries.ITEM.getKey(event.getItem().getItem()).toString();
    if (itemId.isEmpty()) {
      return;
    }

    EntropyAttachmentHandler.addEntropy(player, foodEntropyMap.getOrDefault(itemId, 0));
  }
}
