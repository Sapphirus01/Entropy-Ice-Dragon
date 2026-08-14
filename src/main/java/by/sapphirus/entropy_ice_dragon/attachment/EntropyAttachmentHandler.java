package by.sapphirus.entropy_ice_dragon.attachment;

import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbility;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import java.util.Objects;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;

public final class EntropyAttachmentHandler {
  public static final double MIN_ENTROPY = 0.0;
  public static final double MAX_ENTROPY = 20.0;
  public static final double LOW_ENTROPY_LIMIT = 6.0;
  public static final double BASE_CORE_THRESHOLD = 12.0;
  public static final double MAX_CORE_THRESHOLD = 19.0;
  private static final ResourceKey<DragonAbility> ENTROPY_ICE_CORE_ABILITY =
      ResourceKey.create(
          DragonAbility.REGISTRY, Entropy_ice_dragon.dragonSurvivalId("entropy_ice_core"));

  private EntropyAttachmentHandler() {}

  public static double getEntropy(Player player) {
    return clamp(Objects.requireNonNull(player).getData(EIDAttachments.ENTROPY));
  }

  public static ChangeResult setEntropy(Player player, double value) {
    double oldValue = getEntropy(player);
    return writeEntropy(player, oldValue, value, value - oldValue);
  }

  public static ChangeResult addEntropy(Player player, double amount) {
    double oldValue = getEntropy(player);
    if (Double.isNaN(amount)) {
      return new ChangeResult(oldValue, oldValue, amount, 0.0, true, false);
    }
    return writeEntropy(player, oldValue, oldValue + amount, amount);
  }

  public static ChangeResult subtractEntropy(Player player, double amount) {
    return addEntropy(player, -amount);
  }

  public static double clamp(double value) {
    if (Double.isNaN(value) || value == Double.NEGATIVE_INFINITY) {
      return MIN_ENTROPY;
    }
    if (value == Double.POSITIVE_INFINITY) {
      return MAX_ENTROPY;
    }
    return Math.clamp(value, MIN_ENTROPY, MAX_ENTROPY);
  }

  public static EntropyRange classifyRange(Player player) {
    double entropy = getEntropy(player);
    if (entropy < LOW_ENTROPY_LIMIT) {
      return EntropyRange.LOW;
    }
    if (entropy > getCoreThreshold(player)) {
      return EntropyRange.ABOVE_CORE;
    }
    return EntropyRange.NORMAL;
  }

  /** Classifies the fixed entropy bands used by the entropy-order missile. */
  public static EntropyRange classifyMissileRange(double entropy) {
    double clampedEntropy = clamp(entropy);
    if (clampedEntropy < LOW_ENTROPY_LIMIT) {
      return EntropyRange.LOW;
    }
    if (clampedEntropy < BASE_CORE_THRESHOLD) {
      return EntropyRange.NORMAL;
    }
    return EntropyRange.ABOVE_CORE;
  }

  public static boolean isBelow(Player player, double value) {
    return getEntropy(player) < value;
  }

  public static boolean isAbove(Player player, double value) {
    return getEntropy(player) > value;
  }

  public static boolean isAtOrAbove(Player player, double value) {
    return getEntropy(player) >= value;
  }

  /**
   * Derives the threshold from the ability level so legacy serialized attribute bases cannot pin
   * it.
   */
  public static double getCoreThreshold(Player player) {
    DragonAbilityInstance ability =
        MagicData.getData(Objects.requireNonNull(player)).getAbility(ENTROPY_ICE_CORE_ABILITY);
    int level = ability == null ? DragonAbilityInstance.MIN_LEVEL : ability.level();
    return Math.clamp(BASE_CORE_THRESHOLD + level, BASE_CORE_THRESHOLD, MAX_CORE_THRESHOLD);
  }

  private static ChangeResult writeEntropy(
      Player player, double oldValue, double requestedValue, double requestedDelta) {
    double newValue = clamp(requestedValue);
    boolean wasClamped = Double.compare(requestedValue, newValue) != 0;
    if (player.level().isClientSide) {
      return new ChangeResult(oldValue, oldValue, requestedDelta, 0.0, wasClamped, false);
    }

    player.setData(EIDAttachments.ENTROPY, newValue);
    return new ChangeResult(
        oldValue, newValue, requestedDelta, newValue - oldValue, wasClamped, true);
  }

  public enum EntropyRange {
    LOW,
    NORMAL,
    ABOVE_CORE
  }

  public record ChangeResult(
      double oldValue,
      double newValue,
      double requestedDelta,
      double actualDelta,
      boolean wasClamped,
      boolean wasApplied) {}
}
