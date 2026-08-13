package by.sapphirus.entropy_ice_dragon.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.phys.Vec3;

/** Immutable persistent motion state for one surviving entropy-ice timeline projection. */
public record TimelineProjectionState(
    int projectionIndex,
    Vec3 relativePosition,
    Vec3 velocity,
    int motionPhaseTicks,
    boolean alive,
    long visualSeed) {
  public static final int MAX_PROJECTIONS = 64;
  public static final int MAX_MOTION_PHASE_TICKS = 24_000;
  public static final double MAX_RELATIVE_DISTANCE = 16.0;
  public static final double MAX_SPEED = 0.1;
  public static final double MIN_ORBIT_RADIUS = 1.4;
  public static final double MAX_ORBIT_RADIUS = 3.4;
  public static final double MIN_HEIGHT_OFFSET = 0.55;
  public static final double MAX_HEIGHT_OFFSET = 1.55;

  private static final double FULL_TURN = Math.PI * 2.0;
  private static final int[] ORBIT_PERIOD_TICKS = {1_600, 2_000, 2_400, 3_000};
  private static final int[] SWAY_PERIOD_TICKS = {120, 150, 160, 200};
  private static final double MIN_HORIZONTAL_SWAY = 0.1;
  private static final double MAX_HORIZONTAL_SWAY = 0.22;
  private static final double MIN_VERTICAL_SWAY = 0.06;
  private static final double MAX_VERTICAL_SWAY = 0.14;
  private static final long RADIUS_SALT = 0x6A09E667F3BCC909L;
  private static final long HEIGHT_SALT = 0xBB67AE8584CAA73BL;
  private static final long PERIOD_SALT = 0x3C6EF372FE94F82BL;
  private static final long DIRECTION_SALT = 0xA54FF53A5F1D36F1L;
  private static final long ANGLE_SALT = 0x510E527FADE682D1L;
  private static final long SWAY_X_AMPLITUDE_SALT = 0x9B05688C2B3E6C1FL;
  private static final long SWAY_X_PERIOD_SALT = 0x1F83D9ABFB41BD6BL;
  private static final long SWAY_X_PHASE_SALT = 0x5BE0CD19137E2179L;
  private static final long SWAY_Y_AMPLITUDE_SALT = 0xCBBB9D5DC1059ED8L;
  private static final long SWAY_Y_PERIOD_SALT = 0x629A292A367CD507L;
  private static final long SWAY_Y_PHASE_SALT = 0x9159015A3070DD17L;
  private static final long SWAY_Z_AMPLITUDE_SALT = 0x152FECD8F70E5939L;
  private static final long SWAY_Z_PERIOD_SALT = 0x67332667FFC00B31L;
  private static final long SWAY_Z_PHASE_SALT = 0x8EB44A8768581511L;

  private static final Codec<TimelineProjectionState> BASE_CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.intRange(0, MAX_PROJECTIONS - 1)
                          .fieldOf("projection_index")
                          .forGetter(TimelineProjectionState::projectionIndex),
                      Vec3.CODEC
                          .fieldOf("relative_position")
                          .forGetter(TimelineProjectionState::relativePosition),
                      Vec3.CODEC.fieldOf("velocity").forGetter(TimelineProjectionState::velocity),
                      Codec.intRange(0, MAX_MOTION_PHASE_TICKS - 1)
                          .fieldOf("motion_phase_ticks")
                          .forGetter(TimelineProjectionState::motionPhaseTicks),
                      Codec.BOOL.fieldOf("alive").forGetter(TimelineProjectionState::alive),
                      Codec.LONG
                          .fieldOf("visual_seed")
                          .forGetter(TimelineProjectionState::visualSeed))
                  .apply(instance, TimelineProjectionState::new));

  public static final Codec<TimelineProjectionState> CODEC =
      BASE_CODEC.comapFlatMap(TimelineProjectionState::validateDecoded, state -> state);

  public static TimelineProjectionState create(
      int projectionIndex,
      Vec3 relativePosition,
      Vec3 velocity,
      int motionPhaseTicks,
      long visualSeed) {
    return new TimelineProjectionState(
        projectionIndex, relativePosition, velocity, motionPhaseTicks, true, visualSeed);
  }

  public TimelineProjectionState withMotion(
      Vec3 newRelativePosition, Vec3 newVelocity, int newMotionPhaseTicks) {
    return new TimelineProjectionState(
        this.projectionIndex,
        newRelativePosition,
        newVelocity,
        newMotionPhaseTicks,
        this.alive,
        this.visualSeed);
  }

  public static Vec3 orbitRelativePosition(long visualSeed, int motionPhaseTicks) {
    double radius = orbitRadius(visualSeed);
    double angle = orbitAngle(visualSeed, motionPhaseTicks);
    Vec3 orbit =
        new Vec3(Math.cos(angle) * radius, orbitHeightOffset(visualSeed), Math.sin(angle) * radius);
    return orbit.add(swayOffset(visualSeed, motionPhaseTicks));
  }

  public static Vec3 orbitVelocity(long visualSeed, int motionPhaseTicks) {
    return orbitRelativePosition(visualSeed, motionPhaseTicks + 1)
        .subtract(orbitRelativePosition(visualSeed, motionPhaseTicks));
  }

  private static Vec3 swayOffset(long visualSeed, int motionPhaseTicks) {
    return new Vec3(
        swayComponent(
            visualSeed,
            motionPhaseTicks,
            MIN_HORIZONTAL_SWAY,
            MAX_HORIZONTAL_SWAY,
            SWAY_X_AMPLITUDE_SALT,
            SWAY_X_PERIOD_SALT,
            SWAY_X_PHASE_SALT),
        swayComponent(
            visualSeed,
            motionPhaseTicks,
            MIN_VERTICAL_SWAY,
            MAX_VERTICAL_SWAY,
            SWAY_Y_AMPLITUDE_SALT,
            SWAY_Y_PERIOD_SALT,
            SWAY_Y_PHASE_SALT),
        swayComponent(
            visualSeed,
            motionPhaseTicks,
            MIN_HORIZONTAL_SWAY,
            MAX_HORIZONTAL_SWAY,
            SWAY_Z_AMPLITUDE_SALT,
            SWAY_Z_PERIOD_SALT,
            SWAY_Z_PHASE_SALT));
  }

  private static double swayComponent(
      long visualSeed,
      int motionPhaseTicks,
      double minimumAmplitude,
      double maximumAmplitude,
      long amplitudeSalt,
      long periodSalt,
      long phaseSalt) {
    double amplitude = lerp(minimumAmplitude, maximumAmplitude, sample(visualSeed, amplitudeSalt));
    int periodIndex =
        Math.min(
            SWAY_PERIOD_TICKS.length - 1,
            (int) (sample(visualSeed, periodSalt) * SWAY_PERIOD_TICKS.length));
    int safePhase = Math.floorMod(motionPhaseTicks, MAX_MOTION_PHASE_TICKS);
    double phase =
        sample(visualSeed, phaseSalt) * FULL_TURN
            + FULL_TURN * safePhase / SWAY_PERIOD_TICKS[periodIndex];
    return Math.sin(phase) * amplitude;
  }

  private static double orbitRadius(long visualSeed) {
    return lerp(MIN_ORBIT_RADIUS, MAX_ORBIT_RADIUS, sample(visualSeed, RADIUS_SALT));
  }

  private static double orbitHeightOffset(long visualSeed) {
    return lerp(MIN_HEIGHT_OFFSET, MAX_HEIGHT_OFFSET, sample(visualSeed, HEIGHT_SALT));
  }

  private static double orbitAngle(long visualSeed, int motionPhaseTicks) {
    int safePhase = Math.floorMod(motionPhaseTicks, MAX_MOTION_PHASE_TICKS);
    return sample(visualSeed, ANGLE_SALT) * FULL_TURN + orbitAngularSpeed(visualSeed) * safePhase;
  }

  private static double orbitAngularSpeed(long visualSeed) {
    int periodIndex =
        Math.min(
            ORBIT_PERIOD_TICKS.length - 1,
            (int) (sample(visualSeed, PERIOD_SALT) * ORBIT_PERIOD_TICKS.length));
    double direction = sample(visualSeed, DIRECTION_SALT) < 0.5 ? -1.0 : 1.0;
    return direction * FULL_TURN / ORBIT_PERIOD_TICKS[periodIndex];
  }

  private static double sample(long visualSeed, long salt) {
    long mixed = visualSeed ^ salt;
    mixed ^= mixed >>> 30;
    mixed *= 0xBF58476D1CE4E5B9L;
    mixed ^= mixed >>> 27;
    mixed *= 0x94D049BB133111EBL;
    mixed ^= mixed >>> 31;
    return (mixed >>> 11) * 0x1.0p-53;
  }

  private static double lerp(double minimum, double maximum, double progress) {
    return minimum + (maximum - minimum) * progress;
  }

  public static boolean isValid(TimelineProjectionState state) {
    return state != null
        && state.projectionIndex >= 0
        && state.projectionIndex < MAX_PROJECTIONS
        && finiteVector(state.relativePosition)
        && state.relativePosition.lengthSqr() <= MAX_RELATIVE_DISTANCE * MAX_RELATIVE_DISTANCE
        && finiteVector(state.velocity)
        && state.velocity.lengthSqr() <= MAX_SPEED * MAX_SPEED
        && state.motionPhaseTicks >= 0
        && state.motionPhaseTicks < MAX_MOTION_PHASE_TICKS
        && state.alive;
  }

  private static boolean finiteVector(Vec3 vector) {
    return vector != null
        && Double.isFinite(vector.x)
        && Double.isFinite(vector.y)
        && Double.isFinite(vector.z);
  }

  private static DataResult<TimelineProjectionState> validateDecoded(
      TimelineProjectionState state) {
    return isValid(state)
        ? DataResult.success(state)
        : DataResult.error(() -> "Invalid entropy ice timeline projection state");
  }
}
