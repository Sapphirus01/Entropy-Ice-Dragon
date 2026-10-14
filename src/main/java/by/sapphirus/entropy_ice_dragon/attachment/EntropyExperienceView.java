package by.sapphirus.entropy_ice_dragon.attachment;

/** Owner-only presentation snapshot; gameplay never reads this client-facing attachment. */
public record EntropyExperienceView(
    double corePressure, int coreGraceTicks, int crystallizationTicks, float avatarDamage) {
  public static final EntropyExperienceView EMPTY = new EntropyExperienceView(0.0, 0, 0, 0.0F);

  public EntropyExperienceView {
    corePressure = Double.isFinite(corePressure) ? Math.clamp(corePressure, 0.0, 1.0) : 0.0;
    coreGraceTicks = Math.clamp(coreGraceTicks, 0, 60);
    crystallizationTicks = Math.clamp(crystallizationTicks, 0, 399);
    avatarDamage =
        Float.isFinite(avatarDamage) ? Math.clamp(avatarDamage, 0.0F, 1_000_000.0F) : 0.0F;
  }
}
