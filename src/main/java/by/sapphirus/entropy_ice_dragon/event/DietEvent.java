package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import org.apache.commons.lang3.tuple.ImmutablePair;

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
    if (Objects.isNull(event)) {
      return;
    }

    var itemIdOpt =
        Optional.of(event)
            .filter(e -> e.getEntity() instanceof Player)
            .map(e -> ImmutablePair.of(e, (Player) e.getEntity()))
            .filter(p -> Entropy_ice_dragon.isEntropyIceDragon(p.getRight()))
            .map(ImmutablePair::getLeft)
            .map(Finish::getItem)
            .map(ItemStack::getItem)
            .map(BuiltInRegistries.ITEM::getKey)
            .map(ResourceLocation::toString);
    if (itemIdOpt.isEmpty()) {
      return;
    }

    var player = (Player) event.getEntity();
    EntropyAttachmentHandler.addEntropy(player, foodEntropyMap.getOrDefault(itemIdOpt.get(), 0));
  }
}
