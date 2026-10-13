package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import by.sapphirus.entropy_ice_dragon.utils.EventUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class DietEvent {
  @SubscribeEvent
  public static void onItemUseFinish(Finish event) {
    if (EventUtil.entityEvenNotHasPlayer(event)) {
      return;
    }

    Player player = EventUtil.getPlayerFromEntityEvent(event);
    String itemId = BuiltInRegistries.ITEM.getKey(event.getItem().getItem()).toString();
    EntropyFoodService.consume(player, itemId);
  }
}
