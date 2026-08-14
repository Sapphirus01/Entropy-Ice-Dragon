package by.sapphirus.entropy_ice_dragon.utils;

import lombok.experimental.UtilityClass;
import net.minecraft.world.level.biome.Biome;

@UtilityClass
public final class BiomeUtil {
  private static final float COLD_TEMPERATURE_THRESHOLD = 0.15F;
  private static final float HOT_TEMPERATURE_THRESHOLD = 0.95F;

  public static Climate classifyClimate(Biome biome) {
    float temperature = biome.getBaseTemperature();
    if (temperature < COLD_TEMPERATURE_THRESHOLD) {
      return Climate.COLD;
    }
    if (temperature >= HOT_TEMPERATURE_THRESHOLD) {
      return Climate.HOT;
    }
    return Climate.TEMPERATE;
  }

  public enum Climate {
    COLD,
    TEMPERATE,
    HOT
  }
}
