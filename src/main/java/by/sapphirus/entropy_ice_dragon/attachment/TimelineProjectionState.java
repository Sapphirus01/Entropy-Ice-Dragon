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
  private static final long RADIUS_SALT = 0x6A09E667F3BCC909L;
  private static final long HEIGHT_SALT = 0xBB67AE8584CAA73BL;
  private static final long PERIOD_SALT = 0x3C6EF372FE94F82BL;
  private static final long DIRECTION_SALT = 0xA54FF53A5F1D36F1L;
  private static final long ANGLE_SALT = 0x510E527FADE682D1L;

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
    return new Vec3(
        Math.cos(angle) * radius, orbitHeightOffset(visualSeed), Math.sin(angle) * radius);
  }

  public static Vec3 orbitVelocity(long visualSeed, int motionPhaseTicks) {
    double radius = orbitRadius(visualSeed);
    double angle = orbitAngle(visualSeed, motionPhaseTicks);
    double angularSpeed = orbitAngularSpeed(visualSeed);
    return new Vec3(
        -Math.sin(angle) * radius * angularSpeed, 0.0, Math.cos(angle) * radius * angularSpeed);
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
