package by.sapphirus.entropy_ice_dragon.attachment;

/** Owner-only presentation snapshot; gameplay never reads this client-facing attachment. */
public record EntropyExperienceView(
    double corePressure, int coreGraceTicks, int crystallizationTicks) {
  public static final EntropyExperienceView EMPTY = new EntropyExperienceView(0.0, 0, 0);

  public EntropyExperienceView {
    corePressure = Double.isFinite(corePressure) ? Math.clamp(corePressure, 0.0, 1.0) : 0.0;
    coreGraceTicks = Math.clamp(coreGraceTicks, 0, 60);
    crystallizationTicks = Math.clamp(crystallizationTicks, 0, 399);
  }
}
