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
  public static Boolean playerIsEntropyIceDragon(Player player) {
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

  public static Boolean playerIsNotEntropyIceDragon(Player player) {
    return !playerIsEntropyIceDragon(player);
  }
}
