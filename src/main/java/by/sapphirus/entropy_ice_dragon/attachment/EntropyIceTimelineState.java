package by.sapphirus.entropy_ice_dragon.attachment;

import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Immutable persistent state for one entropy-ice timeline activation or escape window. */
public record EntropyIceTimelineState(
    boolean valid,
    int schemaVersion,
    EntropyBand entropyBand,
    int consumedStacks,
    int initialProjectionCount,
    int remainingProjectionCount,
    Phase phase,
    int remainingInvulnerabilityTicks,
    List<TimelineProjectionState> projections) {
  public static final int CURRENT_SCHEMA_VERSION = 1;
  public static final int MAX_PROJECTIONS = TimelineProjectionState.MAX_PROJECTIONS;
  public static final int ESCAPE_INVULNERABILITY_TICKS = 60;

  public static final EntropyIceTimelineState EMPTY =
      new EntropyIceTimelineState(
          false, CURRENT_SCHEMA_VERSION, EntropyBand.LOW, 0, 0, 0, Phase.ACTIVE, 0, List.of());

  private static final Codec<EntropyBand> ENTROPY_BAND_CODEC =
      Codec.STRING.comapFlatMap(EntropyBand::decode, EntropyBand::serializedName);
  private static final Codec<Phase> PHASE_CODEC =
      Codec.STRING.comapFlatMap(Phase::decode, Phase::serializedName);
  private static final Codec<List<TimelineProjectionState>> PROJECTIONS_CODEC =
      TimelineProjectionState.CODEC.sizeLimitedListOf(MAX_PROJECTIONS);
  private static final Codec<EntropyIceTimelineState> BASE_CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.intRange(CURRENT_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
                          .fieldOf("schema_version")
                          .forGetter(EntropyIceTimelineState::schemaVersion),
                      ENTROPY_BAND_CODEC
                          .fieldOf("entropy_band")
                          .forGetter(EntropyIceTimelineState::entropyBand),
                      Codec.intRange(0, Integer.MAX_VALUE)
                          .fieldOf("consumed_stacks")
                          .forGetter(EntropyIceTimelineState::consumedStacks),
                      Codec.intRange(1, MAX_PROJECTIONS)
                          .fieldOf("initial_projection_count")
                          .forGetter(EntropyIceTimelineState::initialProjectionCount),
                      Codec.intRange(0, MAX_PROJECTIONS)
                          .fieldOf("remaining_projection_count")
                          .forGetter(EntropyIceTimelineState::remainingProjectionCount),
                      PHASE_CODEC.fieldOf("phase").forGetter(EntropyIceTimelineState::phase),
                      Codec.intRange(0, ESCAPE_INVULNERABILITY_TICKS)
                          .optionalFieldOf("remaining_invulnerability_ticks", 0)
                          .forGetter(EntropyIceTimelineState::remainingInvulnerabilityTicks),
                      PROJECTIONS_CODEC
                          .fieldOf("projections")
                          .forGetter(EntropyIceTimelineState::projections))
                  .apply(
                      instance,
                      (schemaVersion,
                          entropyBand,
                          consumedStacks,
                          initialProjectionCount,
                          remainingProjectionCount,
                          phase,
                          remainingInvulnerabilityTicks,
                          projections) ->
                          new EntropyIceTimelineState(
                              true,
                              schemaVersion,
                              entropyBand,
                              consumedStacks,
                              initialProjectionCount,
                              remainingProjectionCount,
                              phase,
                              remainingInvulnerabilityTicks,
                              projections)));

  public static final Codec<EntropyIceTimelineState> CODEC =
      BASE_CODEC.comapFlatMap(EntropyIceTimelineState::validateDecoded, state -> state);

  public EntropyIceTimelineState {
    consumedStacks = EntropyIceStackService.clampStacks(consumedStacks);
    projections = projections == null ? List.of() : List.copyOf(projections);
  }

  @Override
  public List<TimelineProjectionState> projections() {
    return List.copyOf(this.projections);
  }

  public static EntropyIceTimelineState active(
      boolean highEntropy, int consumedStacks, List<TimelineProjectionState> projections) {
    int projectionCount = projections == null ? 0 : projections.size();
    return create(
        highEntropy ? EntropyBand.HIGH : EntropyBand.LOW,
        consumedStacks,
        projectionCount,
        projectionCount,
        Phase.ACTIVE,
        0,
        projections);
  }

  public static EntropyIceTimelineState restored(
      EntropyBand entropyBand,
      int consumedStacks,
      int initialProjectionCount,
      int remainingProjectionCount,
      Phase phase,
      int remainingInvulnerabilityTicks,
      List<TimelineProjectionState> projections) {
    return create(
        entropyBand,
        consumedStacks,
        initialProjectionCount,
        remainingProjectionCount,
        phase,
        remainingInvulnerabilityTicks,
        projections);
  }

  public static EntropyIceTimelineState escaping(
      EntropyIceTimelineState previous, int remainingInvulnerabilityTicks) {
    if (!isValid(previous)) {
      return EMPTY;
    }
    return create(
        previous.entropyBand,
        previous.consumedStacks,
        previous.initialProjectionCount,
        0,
        Phase.ESCAPING,
        remainingInvulnerabilityTicks,
        List.of());
  }

  public EntropyIceTimelineState withPhase(Phase newPhase) {
    return create(
        this.entropyBand,
        this.consumedStacks,
        this.initialProjectionCount,
        this.remainingProjectionCount,
        newPhase,
        this.remainingInvulnerabilityTicks,
        this.projections);
  }

  public EntropyIceTimelineState withProjections(List<TimelineProjectionState> newProjections) {
    int remaining = newProjections == null ? 0 : newProjections.size();
    return create(
        this.entropyBand,
        this.consumedStacks,
        this.initialProjectionCount,
        remaining,
        this.phase,
        this.remainingInvulnerabilityTicks,
        newProjections);
  }

  public EntropyIceTimelineState withRemainingInvulnerabilityTicks(int ticks) {
    return create(
        this.entropyBand,
        this.consumedStacks,
        this.initialProjectionCount,
        this.remainingProjectionCount,
        this.phase,
        ticks,
        this.projections);
  }

  public boolean highEntropy() {
    return this.entropyBand == EntropyBand.HIGH;
  }

  public static boolean isValid(EntropyIceTimelineState state) {
    if (state == null
        || !state.valid
        || state.schemaVersion != CURRENT_SCHEMA_VERSION
        || state.entropyBand == null
        || state.phase == null
        || state.consumedStacks < 0
        || state.initialProjectionCount < 1
        || state.initialProjectionCount > MAX_PROJECTIONS
        || state.remainingProjectionCount < 0
        || state.remainingProjectionCount > state.initialProjectionCount
        || state.projections == null
        || state.projections.size() != state.remainingProjectionCount
        || state.remainingInvulnerabilityTicks < 0
        || state.remainingInvulnerabilityTicks > ESCAPE_INVULNERABILITY_TICKS) {
      return false;
    }

    Set<Integer> projectionIndices = new HashSet<>();
    for (TimelineProjectionState projection : state.projections) {
      if (!TimelineProjectionState.isValid(projection)
          || projection.projectionIndex() >= state.initialProjectionCount
          || !projectionIndices.add(projection.projectionIndex())) {
        return false;
      }
    }

    return switch (state.phase) {
      case ACTIVE, ESCAPE_PENDING, CLEANUP_PENDING ->
          state.remainingProjectionCount > 0 && state.remainingInvulnerabilityTicks == 0;
      case ESCAPING ->
          state.remainingProjectionCount == 0
              && state.projections.isEmpty()
              && state.remainingInvulnerabilityTicks > 0;
    };
  }

  private static EntropyIceTimelineState create(
      EntropyBand entropyBand,
      int consumedStacks,
      int initialProjectionCount,
      int remainingProjectionCount,
      Phase phase,
      int remainingInvulnerabilityTicks,
      List<TimelineProjectionState> projections) {
    EntropyIceTimelineState state =
        new EntropyIceTimelineState(
            true,
            CURRENT_SCHEMA_VERSION,
            entropyBand,
            consumedStacks,
            initialProjectionCount,
            remainingProjectionCount,
            phase,
            remainingInvulnerabilityTicks,
            projections);
    return isValid(state) ? state : EMPTY;
  }

  private static DataResult<EntropyIceTimelineState> validateDecoded(
      EntropyIceTimelineState state) {
    return isValid(state)
        ? DataResult.success(state)
        : DataResult.error(() -> "Invalid entropy ice timeline state");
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
      return DataResult.error(() -> "Unsupported entropy ice timeline band: " + name);
    }
  }

  public enum Phase {
    ACTIVE,
    ESCAPE_PENDING,
    ESCAPING,
    CLEANUP_PENDING;

    private String serializedName() {
      return this.name().toLowerCase(Locale.ROOT);
    }

    private static DataResult<Phase> decode(String name) {
      for (Phase phase : values()) {
        if (phase.serializedName().equals(name)) {
          return DataResult.success(phase);
        }
      }
      return DataResult.error(() -> "Unsupported entropy ice timeline phase: " + name);
    }
  }
}
