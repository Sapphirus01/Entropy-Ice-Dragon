package by.sapphirus.entropy_ice_dragon.utils;

import java.util.Set;
import lombok.experimental.UtilityClass;
import net.minecraft.resources.ResourceLocation;

@UtilityClass
public final class BiomeUtil {
  private static final Set<String> TROPICAL_BIOMES =
      Set.of(
          "minecraft:desert",
          "minecraft:badlands",
          "minecraft:savanna",
          "minecraft:jungle",
          "minecraft:sparse_jungle",
          "minecraft:bamboo_jungle");

  private static final Set<String> POLAR_BIOMES = Set.of("minecraft:grove", "minecraft:ice_spikes");

  public static boolean isTropicalBiome(ResourceLocation biome) {
    return TROPICAL_BIOMES.contains(biome.toString());
  }

  public static boolean isPolarBiome(ResourceLocation biome) {
    return POLAR_BIOMES.contains(biome.toString());
  }
}
