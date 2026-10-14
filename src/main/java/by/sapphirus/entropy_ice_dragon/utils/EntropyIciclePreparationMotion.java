package by.sapphirus.entropy_ice_dragon.utils;

import net.minecraft.world.phys.Vec3;

/** Bounded preparation path with prescribed endpoint velocities (blocks per tick). */
public final class EntropyIciclePreparationMotion {
  private EntropyIciclePreparationMotion() {}

  public static Vec3 position(
      Vec3 start, Vec3 end, Vec3 entryVelocity, Vec3 exitVelocity, double age, double duration) {
    double t = Math.clamp(age, 0.0, duration);
    double u = t / duration;
    double eased = u * u * (3.0 - 2.0 * u);
    double window = Math.min(6.0, duration * 0.5);
    double entry = Math.max(0.0, 1.0 - t / window);
    double exit = Math.max(0.0, 1.0 - (duration - t) / window);
    // These handles have unit derivative at their endpoint and zero value/derivative
    // outside their six-tick window. Long preparation times cannot amplify the handles.
    return start
        .lerp(end, eased)
        .add(entryVelocity.scale(t * entry * entry * entry))
        .add(exitVelocity.scale((t - duration) * exit * exit * exit));
  }

  /** Shortest-arc interpolation, including an explicit axis for opposite directions. */
  public static Vec3 direction(Vec3 from, Vec3 to, double progress) {
    double t = Math.clamp(progress, 0.0, 1.0);
    Vec3 a = from.normalize();
    Vec3 b = to.normalize();
    if (a.lengthSqr() < 1.0E-12) {
      return b;
    }
    if (b.lengthSqr() < 1.0E-12) {
      return a;
    }
    double dot = Math.clamp(a.dot(b), -1.0, 1.0);
    if (dot > 0.9995) {
      return a.lerp(b, t).normalize();
    }
    Vec3 axis = a.cross(b);
    if (axis.lengthSqr() < 1.0E-12) {
      axis = a.cross(Math.abs(a.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0));
    }
    axis = axis.normalize();
    double angle = Math.acos(dot) * t;
    return a.scale(Math.cos(angle)).add(axis.cross(a).scale(Math.sin(angle))).normalize();
  }
}
