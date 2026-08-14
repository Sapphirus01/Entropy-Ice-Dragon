package by.sapphirus.entropy_ice_dragon.attachment;

import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.effect.MobEffectInstance;

/** Immutable, persistent state captured by entropy reverse scale at one point in time. */
public record EntropyReverseScaleSnapshot(
    boolean valid,
    int schemaVersion,
    Phase phase,
    float health,
    float absorption,
    int foodLevel,
    float saturation,
    double entropy,
    List<MobEffectInstance> mobEffects,
    float avatarDamage,
    EffectCompanionState effectCompanions) {
  public static final int CURRENT_SCHEMA_VERSION = 1;
  public static final int MAX_EFFECTS = 128;
  private static final float MAX_SAVED_FLOAT = 1_000_000.0F;

  public static final EntropyReverseScaleSnapshot EMPTY =
      new EntropyReverseScaleSnapshot(
          false,
          CURRENT_SCHEMA_VERSION,
          Phase.ANCHORED,
          0.0F,
          0.0F,
          0,
          0.0F,
          0.0,
          List.of(),
          0.0F,
          EffectCompanionState.EMPTY);

  private static final Codec<Phase> PHASE_CODEC =
      Codec.STRING.comapFlatMap(Phase::decode, Phase::serializedName);
  private static final Codec<List<MobEffectInstance>> MOB_EFFECTS_CODEC =
      MobEffectInstance.CODEC.sizeLimitedListOf(MAX_EFFECTS);
  private static final Codec<EntropyReverseScaleSnapshot> BASE_CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.intRange(CURRENT_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
                          .fieldOf("schema_version")
                          .forGetter(EntropyReverseScaleSnapshot::schemaVersion),
                      PHASE_CODEC.fieldOf("phase").forGetter(EntropyReverseScaleSnapshot::phase),
                      Codec.FLOAT.fieldOf("health").forGetter(EntropyReverseScaleSnapshot::health),
                      Codec.FLOAT
                          .fieldOf("absorption")
                          .forGetter(EntropyReverseScaleSnapshot::absorption),
                      Codec.intRange(0, 20)
                          .fieldOf("food_level")
                          .forGetter(EntropyReverseScaleSnapshot::foodLevel),
                      Codec.FLOAT
                          .fieldOf("saturation")
                          .forGetter(EntropyReverseScaleSnapshot::saturation),
                      Codec.DOUBLE
                          .fieldOf("entropy")
                          .forGetter(EntropyReverseScaleSnapshot::entropy),
                      MOB_EFFECTS_CODEC
                          .fieldOf("mob_effects")
                          .forGetter(EntropyReverseScaleSnapshot::mobEffects),
                      Codec.FLOAT
                          .optionalFieldOf("avatar_damage", 0.0F)
                          .forGetter(EntropyReverseScaleSnapshot::avatarDamage),
                      EffectCompanionState.CODEC
                          .optionalFieldOf("effect_companions", EffectCompanionState.EMPTY)
                          .forGetter(EntropyReverseScaleSnapshot::effectCompanions))
                  .apply(
                      instance,
                      (schemaVersion,
                          phase,
                          health,
                          absorption,
                          foodLevel,
                          saturation,
                          entropy,
                          mobEffects,
                          avatarDamage,
                          effectCompanions) ->
                          new EntropyReverseScaleSnapshot(
                              true,
                              schemaVersion,
                              phase,
                              health,
                              absorption,
                              foodLevel,
                              saturation,
                              entropy,
                              mobEffects,
                              avatarDamage,
                              effectCompanions)));

  public static final Codec<EntropyReverseScaleSnapshot> CODEC =
      BASE_CODEC.comapFlatMap(EntropyReverseScaleSnapshot::validateDecoded, snapshot -> snapshot);

  public EntropyReverseScaleSnapshot {
    mobEffects =
        mobEffects == null
            ? List.of()
            : mobEffects.stream().map(EntropyIceStackService::copyForStorage).toList();
    effectCompanions = effectCompanions == null ? EffectCompanionState.EMPTY : effectCompanions;
  }

  @Override
  public List<MobEffectInstance> mobEffects() {
    return this.mobEffects.stream().map(MobEffectInstance::new).toList();
  }

  public static EntropyReverseScaleSnapshot anchored(
      float health,
      float absorption,
      int foodLevel,
      float saturation,
      double entropy,
      List<MobEffectInstance> mobEffects,
      float avatarDamage,
      EffectCompanionState effectCompanions) {
    EntropyReverseScaleSnapshot snapshot =
        new EntropyReverseScaleSnapshot(
            true,
            CURRENT_SCHEMA_VERSION,
            Phase.ANCHORED,
            health,
            absorption,
            foodLevel,
            saturation,
            entropy,
            mobEffects,
            avatarDamage,
            effectCompanions);
    return isValid(snapshot) ? snapshot : EMPTY;
  }

  public EntropyReverseScaleSnapshot withPhase(Phase newPhase) {
    if (!this.valid || newPhase == null) {
      return EMPTY;
    }
    return new EntropyReverseScaleSnapshot(
        true,
        this.schemaVersion,
        newPhase,
        this.health,
        this.absorption,
        this.foodLevel,
        this.saturation,
        this.entropy,
        this.mobEffects,
        this.avatarDamage,
        this.effectCompanions);
  }

  public static boolean isValid(EntropyReverseScaleSnapshot snapshot) {
    return snapshot != null
        && snapshot.valid
        && snapshot.schemaVersion == CURRENT_SCHEMA_VERSION
        && snapshot.phase != null
        && finiteInRange(snapshot.health, 0.0F, MAX_SAVED_FLOAT)
        && finiteInRange(snapshot.absorption, 0.0F, MAX_SAVED_FLOAT)
        && snapshot.foodLevel >= 0
        && snapshot.foodLevel <= 20
        && finiteInRange(snapshot.saturation, 0.0F, snapshot.foodLevel)
        && Double.isFinite(snapshot.entropy)
        && Double.compare(snapshot.entropy, EntropyAttachmentHandler.clamp(snapshot.entropy)) == 0
        && finiteInRange(snapshot.avatarDamage, 0.0F, MAX_SAVED_FLOAT)
        && EffectCompanionState.isValid(snapshot.effectCompanions)
        && snapshot.mobEffects != null
        && snapshot.mobEffects.size() <= MAX_EFFECTS
        && snapshot.mobEffects.stream().allMatch(effect -> effect != null);
  }

  private static DataResult<EntropyReverseScaleSnapshot> validateDecoded(
      EntropyReverseScaleSnapshot snapshot) {
    return isValid(snapshot)
        ? DataResult.success(snapshot)
        : DataResult.error(() -> "Invalid entropy reverse scale snapshot");
  }

  private static boolean finiteInRange(float value, float minimum, float maximum) {
    return Float.isFinite(value) && value >= minimum && value <= maximum;
  }

  /** Minimum audited state needed to reconstruct effects whose behavior is not self-contained. */
  public record EffectCompanionState(
      int timelineStoredStacks,
      EntropyIceTimelineState timelineState,
      int stormStoredStacks,
      boolean stormOnAttack,
      boolean stormChaosEnabled,
      int stormAttackCooldownTicks,
      EntropyIceAvatarState avatarState) {
    public static final EffectCompanionState EMPTY =
        new EffectCompanionState(
            0, EntropyIceTimelineState.EMPTY, 0, false, false, -1, EntropyIceAvatarState.EMPTY);

    private static final Codec<EffectCompanionState> CODEC =
        RecordCodecBuilder.create(
            instance ->
                instance
                    .group(
                        Codec.intRange(0, Integer.MAX_VALUE)
                            .fieldOf("timeline_stored_stacks")
                            .forGetter(EffectCompanionState::timelineStoredStacks),
                        EntropyIceTimelineState.CODEC
                            .optionalFieldOf("timeline_state", EntropyIceTimelineState.EMPTY)
                            .forGetter(EffectCompanionState::timelineState),
                        Codec.intRange(0, Integer.MAX_VALUE)
                            .fieldOf("storm_stored_stacks")
                            .forGetter(EffectCompanionState::stormStoredStacks),
                        Codec.BOOL
                            .fieldOf("storm_on_attack")
                            .forGetter(EffectCompanionState::stormOnAttack),
                        Codec.BOOL
                            .optionalFieldOf("storm_chaos_enabled", false)
                            .forGetter(EffectCompanionState::stormChaosEnabled),
                        Codec.intRange(-1, 20)
                            .optionalFieldOf("storm_attack_cooldown_ticks", -1)
                            .forGetter(EffectCompanionState::stormAttackCooldownTicks),
                        EntropyIceAvatarState.CODEC
                            .optionalFieldOf("avatar_state", EntropyIceAvatarState.EMPTY)
                            .forGetter(EffectCompanionState::avatarState))
                    .apply(instance, EffectCompanionState::new));

    public EffectCompanionState {
      timelineStoredStacks = EntropyIceStackService.clampStacks(timelineStoredStacks);
      stormStoredStacks = EntropyIceStackService.clampStacks(stormStoredStacks);
      timelineState = timelineState == null ? EntropyIceTimelineState.EMPTY : timelineState;
      avatarState = avatarState == null ? EntropyIceAvatarState.EMPTY : avatarState;
    }

    private static boolean isValid(EffectCompanionState state) {
      return state != null
          && state.timelineStoredStacks >= 0
          && (!state.timelineState.valid() || EntropyIceTimelineState.isValid(state.timelineState))
          && state.stormStoredStacks >= 0
          && state.stormAttackCooldownTicks >= -1
          && state.stormAttackCooldownTicks <= 20
          && (!state.avatarState.valid() || EntropyIceAvatarState.isValid(state.avatarState));
    }
  }

  public enum Phase {
    ANCHORED,
    RESTORE_PENDING;

    private String serializedName() {
      return this.name().toLowerCase(Locale.ROOT);
    }

    private static DataResult<Phase> decode(String name) {
      for (Phase phase : values()) {
        if (phase.serializedName().equals(name)) {
          return DataResult.success(phase);
        }
      }
      return DataResult.error(() -> "Unsupported entropy reverse scale phase: " + name);
    }
  }
}
