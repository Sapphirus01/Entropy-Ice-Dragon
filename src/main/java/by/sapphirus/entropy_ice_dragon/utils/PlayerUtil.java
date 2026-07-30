package by.sapphirus.entropy_ice_dragon.utils;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateHandler;
import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

@UtilityClass
public final class PlayerUtil {
  public static boolean playerIsEntropyIceDragon(Player player) {
    // 通过玩家获取DragonStateProvider的data，通过data获取species并得到它的持有器，通过持有器获取ResourceKey进而获取ResourceLocation，把它和龙生命名空间中的entropy_ice_dragon比对，一致则为熵冰龙
    return Optional.ofNullable(player)
        .map(DragonStateProvider::getData)
        .map(DragonStateHandler::species)
        .flatMap(Holder::unwrapKey)
        .map(ResourceKey::location)
        .map(
            resourceLocation ->
                resourceLocation.equals(
                    ResourceLocation.fromNamespaceAndPath("dragonsurvival", "entropy_ice_dragon")))
        .orElse(false);
  }

  public static boolean playerIsNotEntropyIceDragon(Player player) {
    return !playerIsEntropyIceDragon(player);
  }
}
