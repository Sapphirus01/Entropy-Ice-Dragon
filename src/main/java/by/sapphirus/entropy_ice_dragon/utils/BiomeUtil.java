package by.sapphirus.entropy_ice_dragon.utils;

import java.util.Set;
import lombok.experimental.UtilityClass;
import net.minecraft.resources.ResourceLocation;

@UtilityClass
public final class BiomeUtil {
  private static final Set<ResourceLocation> TROPICAL_BIOMES =
      Set.of(
          ResourceLocation.parse("minecraft:desert"),
          ResourceLocation.parse("minecraft:badlands"),
          ResourceLocation.parse("minecraft:savanna"),
          ResourceLocation.parse("minecraft:jungle"),
          ResourceLocation.parse("minecraft:sparse_jungle"),
          ResourceLocation.parse("minecraft:bamboo_jungle"));

  private static final Set<ResourceLocation> POLAR_BIOMES =
      Set.of(
          ResourceLocation.parse("minecraft:grove"),
          ResourceLocation.parse("minecraft:ice_spikes"));

  public static boolean isTropicalBiome(ResourceLocation biome) {
    return TROPICAL_BIOMES.contains(biome);
  }

  public static boolean isPolarBiome(ResourceLocation biome) {
    return POLAR_BIOMES.contains(biome);
  }
}
