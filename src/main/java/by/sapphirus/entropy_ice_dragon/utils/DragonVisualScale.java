package by.sapphirus.entropy_ice_dragon.utils;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Keeps addon-owned visuals proportional to the owning Dragon Survival player's size. */
public final class DragonVisualScale {
  /** Default Dragon Survival 2.0.51 player scale at adult growth 50. */
  public static final float SCALE_AT_GROWTH_50 = 1.20F;

  /** Default Dragon Survival 2.0.51 player scale at ancient growth 70. */
  public static final float SCALE_AT_GROWTH_70 = 1.70F;

  /** Default Dragon Survival 2.0.51 player scale at ancient growth 120. */
  public static final float SCALE_AT_GROWTH_120 = 2.95F;

  private static final double MINIMUM_GROWTH = 10.0;
  private static final double NEWBORN_END_GROWTH = 25.0;
  private static final double YOUNG_END_GROWTH = 40.0;
  private static final double ADULT_END_GROWTH = 60.0;
  private static final double UNMODIFIED_MODEL_END_GROWTH = 120.0;
  private static final double HIGH_GROWTH_COMPRESSION_START = 150.0;
  private static final double MAXIMUM_GROWTH = 300.0;

  private static final double ORDER_ORBIT_LOW_END_GROWTH = 35.0;
  private static final double ICICLE_OFFSET_STABLE_START_GROWTH = 50.0;
  private static final double ICICLE_OFFSET_STABLE_END_GROWTH = 80.0;
  private static final double REVERSE_SCALE_STABLE_START_GROWTH = 130.0;
  private static final double REVERSE_SCALE_STABLE_END_GROWTH = 220.0;

  private static final double SCALE_AT_GROWTH_35 = 0.45 + 10.0 / 30.0;
  private static final double SCALE_AT_GROWTH_80 = 1.95;

  private static final double MINIMUM_ICICLE_SPAWN_RADIUS = 1.5;
  private static final double ICICLE_SPAWN_WIDTH_CLEARANCE = 0.75;

  // Low-growth readability anchors: +150% at growth 10, +60% at 25, unchanged at 40.
  private static final double MODEL_SCALE_AT_GROWTH_10 = 0.625;
  private static final double MODEL_SCALE_AT_GROWTH_25 = 0.72;
  private static final double MODEL_SCALE_AT_GROWTH_40 = 0.95;

  // High-growth compression anchors: unchanged at 120, -20% at 150, -50% at 300.
  private static final double MODEL_SCALE_AT_GROWTH_120 = 2.95;
  private static final double MODEL_SCALE_AT_GROWTH_150 = 2.96;
  private static final double MODEL_SCALE_AT_GROWTH_300 = 3.725;

  private DragonVisualScale() {}

  /**
   * Returns 1 at the reference size and otherwise follows the owner's physical size ratio. Use this
   * for distances and radii, which must remain proportional to the player's actual model.
   */
  public static float relativeTo(Entity owner, float referenceScale) {
    if (!(owner instanceof Player player)
        || !Float.isFinite(referenceScale)
        || referenceScale <= 0.0F) {
      return 1.0F;
    }
    float actualScale = player.getScale();
    return Float.isFinite(actualScale) && actualScale > 0.0F ? actualScale / referenceScale : 1.0F;
  }

  /** Returns a model scale with low-growth readability compensation and high-growth compression. */
  public static float modelScale(Entity owner) {
    return adjustedModelScale(owner, true);
  }

  /** Returns the full model curve relative to a reference scale. */
  public static float modelRelativeTo(Entity owner, float referenceScale) {
    return relativeModelScale(owner, referenceScale, true);
  }

  /**
   * Returns the low-growth readability curve without high-growth compression. This is used for
   * visuals that were only reported as too small for young dragons.
   */
  public static float lowGrowthModelRelativeTo(Entity owner, float referenceScale) {
    return relativeModelScale(owner, referenceScale, false);
  }

  /** Returns the model curve with an additional 10% compression from growth 120 onward. */
  public static float icicleModelScale(Entity owner) {
    return modelScale(owner) * icicleHighGrowthMultiplier(owner);
  }

  /** Returns the icicle-specific model curve relative to a reference scale. */
  public static float icicleModelRelativeTo(Entity owner, float referenceScale) {
    if (!(owner instanceof Player player)
        || !Float.isFinite(player.getScale())
        || player.getScale() <= 0.0F
        || !Float.isFinite(referenceScale)
        || referenceScale <= 0.0F) {
      return 1.0F;
    }
    return modelScale(owner) * icicleHighGrowthMultiplier(owner) / referenceScale;
  }

  /**
   * Fits the entropy-order fragment orbit to the growth ranges reported as visually correct. The
   * original physical ratio remains unchanged from growth 35 through 50, while both tails use a
   * square-root response so they do not collapse for newborns or over-expand for ancient dragons.
   */
  public static float orderMissileOrbitRelativeTo(Entity owner) {
    if (!(owner instanceof Player player)
        || !Float.isFinite(player.getScale())
        || player.getScale() <= 0.0F) {
      return 1.0F;
    }

    double growth = dragonGrowth(player);
    if (!Double.isFinite(growth)) {
      return relativeTo(owner, SCALE_AT_GROWTH_50);
    }

    double actualScale = player.getScale();
    double factor;
    if (growth < ORDER_ORBIT_LOW_END_GROWTH) {
      factor =
          (SCALE_AT_GROWTH_35 / SCALE_AT_GROWTH_50) * Math.sqrt(actualScale / SCALE_AT_GROWTH_35);
    } else if (growth <= ICICLE_OFFSET_STABLE_START_GROWTH) {
      factor = actualScale / SCALE_AT_GROWTH_50;
    } else {
      factor = Math.sqrt(actualScale / SCALE_AT_GROWTH_50);
    }
    return positiveFiniteOrDefault(factor, 1.0F);
  }

  /** Particle emissions per client tick for each orbiting entropy-order fragment. */
  public static float orderFragmentParticlesPerTick(Entity owner) {
    if (!(owner instanceof Player player)) {
      return 0.5F;
    }
    double growth = dragonGrowth(player);
    if (!Double.isFinite(growth)) {
      return 0.5F;
    }

    double boundedGrowth = Math.clamp(growth, MINIMUM_GROWTH, MAXIMUM_GROWTH);
    double density;
    if (boundedGrowth < ICICLE_OFFSET_STABLE_START_GROWTH) {
      density =
          smoothLerp(
              0.25,
              0.5,
              inverseLerp(boundedGrowth, MINIMUM_GROWTH, ICICLE_OFFSET_STABLE_START_GROWTH));
    } else if (boundedGrowth < UNMODIFIED_MODEL_END_GROWTH) {
      density =
          smoothLerp(
              0.5,
              1.2,
              inverseLerp(
                  boundedGrowth, ICICLE_OFFSET_STABLE_START_GROWTH, UNMODIFIED_MODEL_END_GROWTH));
    } else {
      density =
          smoothLerp(
              1.2, 1.75, inverseLerp(boundedGrowth, UNMODIFIED_MODEL_END_GROWTH, MAXIMUM_GROWTH));
    }
    return positiveFiniteOrDefault(density, 0.5F);
  }

  /**
   * Samples an annular icicle spawn distance. Growth 50-80 keeps the existing six-block range;
   * smaller dragons use less distance and larger dragons use more, while the inner radius keeps
   * projectiles away from the player's head and camera.
   */
  public static double sampleIcicleSpawnRadius(
      Player player, double referenceMaximumRadius, double randomSample) {
    if (player == null
        || !Double.isFinite(referenceMaximumRadius)
        || referenceMaximumRadius <= 0.0) {
      return 0.0;
    }

    double maximumRadius = referenceMaximumRadius * icicleSpawnRadiusMultiplier(player);
    double minimumRadius =
        Math.max(MINIMUM_ICICLE_SPAWN_RADIUS, player.getBbWidth() * ICICLE_SPAWN_WIDTH_CLEARANCE);
    minimumRadius = Math.min(minimumRadius, maximumRadius * 0.8);
    double sample = Math.clamp(randomSample, 0.0, 1.0);
    return minimumRadius + (maximumRadius - minimumRadius) * sample;
  }

  /**
   * Range multiplier for particles centered on the player. Growth 50-80 preserves the authored
   * range, while both tails follow the square-root physical-size response used by icicle offsets.
   */
  public static float particleRangeMultiplier(Entity owner) {
    if (!(owner instanceof Player player)) {
      return 1.0F;
    }
    return Math.clamp(icicleSpawnRadiusMultiplier(player), 0.45F, 2.0F);
  }

  /** Bounded emission-density multiplier for player-centered particle effects. */
  public static float particleDensityMultiplier(Entity owner) {
    return Math.clamp(particleRangeMultiplier(owner), 0.5F, 1.75F);
  }

  /** Scales a bounded burst count without allowing an active effect to disappear entirely. */
  public static int particleCount(Entity owner, int referenceCount) {
    if (referenceCount <= 0) {
      return 0;
    }
    double scaledCount = referenceCount * particleDensityMultiplier(owner);
    return Math.max(1, (int) Math.round(Math.min(4096.0, scaledCount)));
  }

  /**
   * Converts greater density into a shorter emission interval and lower density into a longer one.
   */
  public static int particleInterval(Entity owner, int referenceInterval) {
    if (referenceInterval <= 1) {
      return 1;
    }
    return Math.max(1, Math.round(referenceInterval / particleDensityMultiplier(owner)));
  }

  /**
   * Density multiplier used only while an icicle is growing. Its flying trail intentionally keeps
   * the authored density, while growth particles remain sparser at every dragon size.
   */
  public static float icicleGrowthParticleDensityMultiplier(Entity owner) {
    return Math.clamp(particleDensityMultiplier(owner) * 0.55F, 0.25F, 0.9F);
  }

  /** Square-root physical-size fit for the entropy reverse-scale orbit radius. */
  public static float reverseScaleOrbitRadiusMultiplier(Entity owner) {
    double baseMultiplier = Math.sqrt(actualOrDefault(owner));
    return positiveFiniteOrDefault(baseMultiplier * reverseScaleRadiusCorrection(owner), 1.0F);
  }

  /** Height correction that leaves the tested growth 130-220 range unchanged. */
  public static float reverseScaleCenterHeightMultiplier(Entity owner) {
    if (!(owner instanceof Player player)) {
      return 1.0F;
    }
    double growth = dragonGrowth(player);
    if (!Double.isFinite(growth)) {
      return 1.0F;
    }

    double boundedGrowth = Math.clamp(growth, MINIMUM_GROWTH, MAXIMUM_GROWTH);
    double multiplier;
    if (boundedGrowth < 110.0) {
      multiplier = smoothLerp(1.18, 1.05, inverseLerp(boundedGrowth, MINIMUM_GROWTH, 110.0));
    } else if (boundedGrowth < REVERSE_SCALE_STABLE_START_GROWTH) {
      multiplier =
          smoothLerp(
              1.05, 1.0, inverseLerp(boundedGrowth, 110.0, REVERSE_SCALE_STABLE_START_GROWTH));
    } else if (boundedGrowth <= REVERSE_SCALE_STABLE_END_GROWTH) {
      multiplier = 1.0;
    } else if (boundedGrowth < 230.0) {
      multiplier =
          smoothLerp(
              1.0, 0.985, inverseLerp(boundedGrowth, REVERSE_SCALE_STABLE_END_GROWTH, 230.0));
    } else {
      multiplier = smoothLerp(0.985, 0.93, inverseLerp(boundedGrowth, 230.0, MAXIMUM_GROWTH));
    }
    return positiveFiniteOrDefault(multiplier, 1.0F);
  }

  /** Returns the owning player's actual physical scale, or 1 when it is unavailable. */
  public static float actualOrDefault(Entity owner) {
    if (!(owner instanceof Player player)) {
      return 1.0F;
    }
    float currentScale = player.getScale();
    return Float.isFinite(currentScale) && currentScale > 0.0F ? currentScale : 1.0F;
  }

  /** Dragon Survival 2.0.51 default growth-to-scale mapping from its four stage definitions. */
  public static float defaultScaleAtGrowth(double growth) {
    double boundedGrowth = Math.clamp(growth, MINIMUM_GROWTH, MAXIMUM_GROWTH);
    if (boundedGrowth < NEWBORN_END_GROWTH) {
      return (float) (0.25 + 0.013 * (boundedGrowth - MINIMUM_GROWTH));
    }
    if (boundedGrowth < YOUNG_END_GROWTH) {
      return (float) (0.45 + (boundedGrowth - NEWBORN_END_GROWTH) / 30.0);
    }
    if (boundedGrowth < ADULT_END_GROWTH) {
      return (float) (0.95 + 0.025 * (boundedGrowth - YOUNG_END_GROWTH));
    }
    return (float) (1.45 + 0.025 * (boundedGrowth - ADULT_END_GROWTH));
  }

  private static float relativeModelScale(
      Entity owner, float referenceScale, boolean compressHighGrowth) {
    if (!(owner instanceof Player player)
        || !Float.isFinite(player.getScale())
        || player.getScale() <= 0.0F
        || !Float.isFinite(referenceScale)
        || referenceScale <= 0.0F) {
      return 1.0F;
    }
    return adjustedModelScale(owner, compressHighGrowth) / referenceScale;
  }

  private static float adjustedModelScale(Entity owner, boolean compressHighGrowth) {
    float actualScale = actualOrDefault(owner);
    if (!(owner instanceof Player player) || !DragonStateProvider.isDragon(player)) {
      return actualScale;
    }

    double growth = dragonGrowth(player);
    if (!Double.isFinite(growth) || growth < MINIMUM_GROWTH) {
      return actualScale;
    }

    double expectedScale = defaultScaleAtGrowth(growth);
    double shapedScale = shapedModelScaleAtGrowth(growth, compressHighGrowth);
    double adjustedScale = shapedScale * actualScale / expectedScale;
    return Double.isFinite(adjustedScale) && adjustedScale > 0.0
        ? (float) adjustedScale
        : actualScale;
  }

  private static double shapedModelScaleAtGrowth(double growth, boolean compressHighGrowth) {
    double boundedGrowth = Math.clamp(growth, MINIMUM_GROWTH, MAXIMUM_GROWTH);
    if (boundedGrowth < NEWBORN_END_GROWTH) {
      return smoothLerp(
          MODEL_SCALE_AT_GROWTH_10,
          MODEL_SCALE_AT_GROWTH_25,
          inverseLerp(boundedGrowth, MINIMUM_GROWTH, NEWBORN_END_GROWTH));
    }
    if (boundedGrowth < YOUNG_END_GROWTH) {
      return smoothLerp(
          MODEL_SCALE_AT_GROWTH_25,
          MODEL_SCALE_AT_GROWTH_40,
          inverseLerp(boundedGrowth, NEWBORN_END_GROWTH, YOUNG_END_GROWTH));
    }
    if (!compressHighGrowth || boundedGrowth <= UNMODIFIED_MODEL_END_GROWTH) {
      return defaultScaleAtGrowth(boundedGrowth);
    }
    if (boundedGrowth < HIGH_GROWTH_COMPRESSION_START) {
      return smoothLerp(
          MODEL_SCALE_AT_GROWTH_120,
          MODEL_SCALE_AT_GROWTH_150,
          inverseLerp(boundedGrowth, UNMODIFIED_MODEL_END_GROWTH, HIGH_GROWTH_COMPRESSION_START));
    }
    return smoothLerp(
        MODEL_SCALE_AT_GROWTH_150,
        MODEL_SCALE_AT_GROWTH_300,
        inverseLerp(boundedGrowth, HIGH_GROWTH_COMPRESSION_START, MAXIMUM_GROWTH));
  }

  private static float icicleHighGrowthMultiplier(Entity owner) {
    if (!(owner instanceof Player player)) {
      return 1.0F;
    }
    double growth = dragonGrowth(player);
    if (!Double.isFinite(growth) || growth <= 100.0) {
      return 1.0F;
    }
    double multiplier =
        growth < UNMODIFIED_MODEL_END_GROWTH
            ? smoothLerp(1.0, 0.9, inverseLerp(growth, 100.0, UNMODIFIED_MODEL_END_GROWTH))
            : 0.9;
    return positiveFiniteOrDefault(multiplier, 1.0F);
  }

  private static float icicleSpawnRadiusMultiplier(Player player) {
    float actualScale = player.getScale();
    if (!Float.isFinite(actualScale) || actualScale <= 0.0F) {
      return 1.0F;
    }
    double growth = dragonGrowth(player);
    if (!Double.isFinite(growth)) {
      return 1.0F;
    }

    double expectedScale = defaultScaleAtGrowth(growth);
    double externalScaleMultiplier = Math.sqrt(actualScale / expectedScale);
    double growthMultiplier;
    if (growth < ICICLE_OFFSET_STABLE_START_GROWTH) {
      growthMultiplier = Math.sqrt(expectedScale / SCALE_AT_GROWTH_50);
    } else if (growth <= ICICLE_OFFSET_STABLE_END_GROWTH) {
      growthMultiplier = 1.0;
    } else {
      growthMultiplier = Math.sqrt(expectedScale / SCALE_AT_GROWTH_80);
    }
    return positiveFiniteOrDefault(growthMultiplier * externalScaleMultiplier, 1.0F);
  }

  private static float reverseScaleRadiusCorrection(Entity owner) {
    if (!(owner instanceof Player player)) {
      return 1.0F;
    }
    double growth = dragonGrowth(player);
    if (!Double.isFinite(growth)) {
      return 1.0F;
    }

    double boundedGrowth = Math.clamp(growth, MINIMUM_GROWTH, MAXIMUM_GROWTH);
    double correction;
    if (boundedGrowth < 110.0) {
      correction = smoothLerp(0.75, 0.94, inverseLerp(boundedGrowth, MINIMUM_GROWTH, 110.0));
    } else if (boundedGrowth < REVERSE_SCALE_STABLE_START_GROWTH) {
      correction =
          smoothLerp(
              0.94, 1.0, inverseLerp(boundedGrowth, 110.0, REVERSE_SCALE_STABLE_START_GROWTH));
    } else if (boundedGrowth <= REVERSE_SCALE_STABLE_END_GROWTH) {
      correction = 1.0;
    } else if (boundedGrowth < 230.0) {
      correction =
          smoothLerp(1.0, 1.05, inverseLerp(boundedGrowth, REVERSE_SCALE_STABLE_END_GROWTH, 230.0));
    } else {
      correction = smoothLerp(1.05, 1.25, inverseLerp(boundedGrowth, 230.0, MAXIMUM_GROWTH));
    }
    return positiveFiniteOrDefault(correction, 1.0F);
  }

  private static double dragonGrowth(Player player) {
    if (!DragonStateProvider.isDragon(player)) {
      return Double.NaN;
    }
    double growth = DragonStateProvider.getData(player).getGrowth();
    return Double.isFinite(growth) && growth >= MINIMUM_GROWTH ? growth : Double.NaN;
  }

  private static float positiveFiniteOrDefault(double value, float fallback) {
    return Double.isFinite(value) && value > 0.0 ? (float) value : fallback;
  }

  private static double inverseLerp(double value, double start, double end) {
    return Math.clamp((value - start) / (end - start), 0.0, 1.0);
  }

  private static double smoothLerp(double start, double end, double progress) {
    double smoothProgress = progress * progress * (3.0 - 2.0 * progress);
    return start + (end - start) * smoothProgress;
  }
}
