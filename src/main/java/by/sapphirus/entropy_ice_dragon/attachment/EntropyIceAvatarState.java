package by.sapphirus.entropy_ice_dragon.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;

/** Immutable persistent state for one entropy-ice-avatar activation. */
public record EntropyIceAvatarState(
    boolean valid,
    int schemaVersion,
    int skillLevel,
    EntropyBand entropyBand,
    float accumulatedDamage,
    int generationProgressTicks,
    Phase phase) {
  public static final int CURRENT_SCHEMA_VERSION = 1;
  public static final int MIN_SKILL_LEVEL = 1;
  public static final int MAX_SKILL_LEVEL = 4;
  public static final float MAX_ACCUMULATED_DAMAGE = 1_000_000.0F;

  public static final EntropyIceAvatarState EMPTY =
      new EntropyIceAvatarState(
          false, CURRENT_SCHEMA_VERSION, MIN_SKILL_LEVEL, EntropyBand.LOW, 0.0F, 0, Phase.ACTIVE);

  private static final Codec<EntropyBand> ENTROPY_BAND_CODEC =
      Codec.STRING.comapFlatMap(EntropyBand::decode, EntropyBand::serializedName);
  private static final Codec<Phase> PHASE_CODEC =
      Codec.STRING.comapFlatMap(Phase::decode, Phase::serializedName);
  private static final Codec<EntropyIceAvatarState> BASE_CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.intRange(CURRENT_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
                          .fieldOf("schema_version")
                          .forGetter(EntropyIceAvatarState::schemaVersion),
                      Codec.intRange(MIN_SKILL_LEVEL, MAX_SKILL_LEVEL)
                          .fieldOf("skill_level")
                          .forGetter(EntropyIceAvatarState::skillLevel),
                      ENTROPY_BAND_CODEC
                          .fieldOf("entropy_band")
                          .forGetter(EntropyIceAvatarState::entropyBand),
                      Codec.FLOAT
                          .fieldOf("accumulated_damage")
                          .forGetter(EntropyIceAvatarState::accumulatedDamage),
                      Codec.intRange(0, maximumGenerationIntervalTicks() - 1)
                          .fieldOf("generation_progress_ticks")
                          .forGetter(EntropyIceAvatarState::generationProgressTicks),
                      PHASE_CODEC.fieldOf("phase").forGetter(EntropyIceAvatarState::phase))
                  .apply(
                      instance,
                      (schemaVersion,
                          skillLevel,
                          entropyBand,
                          accumulatedDamage,
                          generationProgressTicks,
                          phase) ->
                          new EntropyIceAvatarState(
                              true,
                              schemaVersion,
                              skillLevel,
                              entropyBand,
                              accumulatedDamage,
                              generationProgressTicks,
                              phase)));

  public static final Codec<EntropyIceAvatarState> CODEC =
      BASE_CODEC.comapFlatMap(EntropyIceAvatarState::validateDecoded, state -> state);

  public static EntropyIceAvatarState active(int skillLevel, boolean highEntropy) {
    return create(skillLevel, highEntropy, 0.0F, 0, Phase.ACTIVE);
  }

  public static EntropyIceAvatarState restored(
      int skillLevel,
      boolean highEntropy,
      float accumulatedDamage,
      int generationProgressTicks,
      Phase phase) {
    return create(skillLevel, highEntropy, accumulatedDamage, generationProgressTicks, phase);
  }

  private static EntropyIceAvatarState create(
      int skillLevel,
      boolean highEntropy,
      float accumulatedDamage,
      int generationProgressTicks,
      Phase phase) {
    EntropyIceAvatarState state =
        new EntropyIceAvatarState(
            true,
            CURRENT_SCHEMA_VERSION,
            skillLevel,
            highEntropy ? EntropyBand.HIGH : EntropyBand.LOW,
            accumulatedDamage,
            generationProgressTicks,
            phase);
    return isValid(state) ? state : EMPTY;
  }

  public EntropyIceAvatarState withAccumulatedDamage(float damage) {
    return create(
        this.skillLevel, this.highEntropy(), damage, this.generationProgressTicks, this.phase);
  }

  public EntropyIceAvatarState withGenerationProgressTicks(int progressTicks) {
    return create(
        this.skillLevel, this.highEntropy(), this.accumulatedDamage, progressTicks, this.phase);
  }

  public EntropyIceAvatarState withPhase(Phase newPhase) {
    return create(
        this.skillLevel,
        this.highEntropy(),
        this.accumulatedDamage,
        this.generationProgressTicks,
        newPhase);
  }

  public boolean highEntropy() {
    return this.entropyBand == EntropyBand.HIGH;
  }

  public int generationIntervalTicks() {
    return generationIntervalTicks(this.skillLevel);
  }

  public static int generationIntervalTicks(int skillLevel) {
    return (7 - Math.clamp(skillLevel, MIN_SKILL_LEVEL, MAX_SKILL_LEVEL)) * 20;
  }

  public static boolean isValid(EntropyIceAvatarState state) {
    if (state == null
        || !state.valid
        || state.schemaVersion != CURRENT_SCHEMA_VERSION
        || state.skillLevel < MIN_SKILL_LEVEL
        || state.skillLevel > MAX_SKILL_LEVEL
        || state.entropyBand == null
        || state.phase == null
        || !Float.isFinite(state.accumulatedDamage)
        || state.accumulatedDamage < 0.0F
        || state.accumulatedDamage > MAX_ACCUMULATED_DAMAGE) {
      return false;
    }
    return state.generationProgressTicks >= 0
        && state.generationProgressTicks < state.generationIntervalTicks();
  }

  private static int maximumGenerationIntervalTicks() {
    return generationIntervalTicks(MIN_SKILL_LEVEL);
  }

  private static DataResult<EntropyIceAvatarState> validateDecoded(EntropyIceAvatarState state) {
    return isValid(state)
        ? DataResult.success(state)
        : DataResult.error(() -> "Invalid entropy ice avatar state");
  }

  public enum EntropyBand {
    LOW,
    HIGH;

    private String serializedName() {
      return this.name().toLowerCase(Locale.ROOT);
    }

    private static DataResult<EntropyBand> decode(String name) {
      for (EntropyBand band : values()) {
        if (band.serializedName().equals(name)) {
          return DataResult.success(band);
        }
      }
      return DataResult.error(() -> "Unsupported entropy ice avatar band: " + name);
    }
  }

  public enum Phase {
    ACTIVE,
    SETTLEMENT_PENDING;

    private String serializedName() {
      return this.name().toLowerCase(Locale.ROOT);
    }

    private static DataResult<Phase> decode(String name) {
      for (Phase phase : values()) {
        if (phase.serializedName().equals(name)) {
          return DataResult.success(phase);
        }
      }
      return DataResult.error(() -> "Unsupported entropy ice avatar phase: " + name);
    }
  }
}
