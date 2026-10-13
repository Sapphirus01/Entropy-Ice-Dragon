package by.sapphirus.entropy_ice_dragon.service;

/** Side-independent curves shared by the entropy passives. */
public final class EntropyExperienceMath {
  private EntropyExperienceMath() {}

  public static double smoothstep(double start, double end, double value) {
    if (!Double.isFinite(start)
        || !Double.isFinite(end)
        || !Double.isFinite(value)
        || end <= start) {
      return 0.0;
    }
    if (value <= start) {
      return 0.0;
    }
    if (value >= end) {
      return 1.0;
    }
    double span = end - start;
    double fraction =
        Double.isFinite(span)
            ? (value - start) / span
            : (value * 0.5 - start * 0.5) / (end * 0.5 - start * 0.5);
    return fraction * fraction * (3.0 - 2.0 * fraction);
  }

  public static double damageTakenMultiplier(double entropy) {
    if (!Double.isFinite(entropy)) {
      return 1.0;
    }
    return 0.5 + 0.5 * smoothstep(5.0, 9.0, entropy) + 0.5 * smoothstep(13.0, 17.0, entropy);
  }

  public static double mainHandDamageMultiplier(double entropy) {
    return 1.0 + (Double.isFinite(entropy) ? smoothstep(13.0, 17.0, entropy) : 0.0);
  }

  public static double manaRegenerationBonus(double entropy) {
    return Double.isFinite(entropy) ? 0.5 * smoothstep(13.0, 17.0, entropy) : 0.0;
  }

  public static float tenacityDamage(float damage, float scale) {
    if (!Float.isFinite(damage) || damage <= 0.0F) {
      return 0.0F;
    }
    if (!Float.isFinite(scale) || scale <= 0.0F) {
      return damage;
    }
    double normalizedDamage = (double) damage / scale;
    if (normalizedDamage <= 3.0) {
      return 0.0F;
    }
    if (normalizedDamage < 6.0) {
      return (float) (3.0 * scale * smoothstep(3.0, 6.0, normalizedDamage));
    }
    if (normalizedDamage <= 8.0) {
      return 3.0F * scale;
    }
    if (normalizedDamage < 10.0) {
      double release = smoothstep(8.0, 10.0, normalizedDamage);
      return (float) (3.0 * scale + (damage - 3.0 * scale) * release);
    }
    return damage;
  }

  /** Remaining grace blends the entropy-dependent protection back toward full protection. */
  public static double fireDamageMultiplier(double entropy, double threshold, int graceTicks) {
    if (!Double.isFinite(entropy) || !Double.isFinite(threshold) || threshold <= 0.0) {
      return 1.0;
    }
    if (entropy < threshold) {
      return 0.0;
    }
    double entropyExposure = smoothstep(threshold, threshold + 2.0, entropy);
    double graceProtection = smoothstep(0.0, 40.0, Math.clamp(graceTicks, 0, 40));
    return entropyExposure * (1.0 - graceProtection);
  }
}
