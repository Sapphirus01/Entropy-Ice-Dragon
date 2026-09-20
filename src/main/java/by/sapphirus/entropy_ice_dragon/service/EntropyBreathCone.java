package by.sapphirus.entropy_ice_dragon.service;

import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared server-side cone geometry for entropy breath entity and block targeting. */
public record EntropyBreathCone(
    Vec3 origin, Vec3 direction, double range, double tangentHalfAngle, AABB bounds) {
  /** The documented range is the cone's axial height; widening must not extend that height. */
  public static final double FULL_ANGLE_DEGREES = 58.0;

  private static final double HALF_ANGLE_RADIANS = Math.toRadians(FULL_ANGLE_DEGREES / 2.0);
  private static final double TANGENT_HALF_ANGLE = Math.tan(HALF_ANGLE_RADIANS);

  public static EntropyBreathCone fromPlayer(ServerPlayer player, double range) {
    return create(player, range, TANGENT_HALF_ANGLE);
  }

  public static EntropyBreathCone fromPlayer(
      ServerPlayer player, double range, double fullAngleDegrees) {
    double halfAngleRadians = Math.toRadians(fullAngleDegrees / 2.0);
    return create(player, range, Math.tan(halfAngleRadians));
  }

  private static EntropyBreathCone create(
      ServerPlayer player, double range, double tangentHalfAngle) {
    Vec3 origin = player.getEyePosition();
    Vec3 direction = player.getLookAngle().normalize();
    Vec3 end = origin.add(direction.scale(range));
    double baseRadius = range * tangentHalfAngle;
    AABB bounds = createBounds(origin, end, direction, baseRadius);
    return new EntropyBreathCone(origin, direction, range, tangentHalfAngle, bounds);
  }

  public boolean contains(Vec3 point) {
    Vec3 offset = point.subtract(origin);
    double axialDistance = direction.dot(offset);
    if (axialDistance < 0.0 || axialDistance > range) {
      return false;
    }

    double radialDistanceSquared =
        Math.max(0.0, offset.lengthSqr() - axialDistance * axialDistance);
    double maximumRadius = axialDistance * tangentHalfAngle;
    return radialDistanceSquared <= maximumRadius * maximumRadius + 1.0E-8;
  }

  /** Finds a body point instead of requiring the target's eyes to sit inside the cone. */
  public Optional<Vec3> findHitPoint(AABB targetBounds) {
    if (targetBounds.contains(origin)) {
      return Optional.of(origin);
    }

    Vec3 axisEnd = origin.add(direction.scale(range));
    Optional<Vec3> axisIntersection = targetBounds.clip(origin, axisEnd);
    if (axisIntersection.isPresent()) {
      return axisIntersection;
    }

    Vec3 center = targetBounds.getCenter();
    double xInset = targetBounds.getXsize() * 0.1;
    double yInset = targetBounds.getYsize() * 0.15;
    double zInset = targetBounds.getZsize() * 0.1;
    double[] xSamples = {targetBounds.minX + xInset, center.x, targetBounds.maxX - xInset};
    double[] ySamples = {targetBounds.minY + yInset, center.y, targetBounds.maxY - yInset};
    double[] zSamples = {targetBounds.minZ + zInset, center.z, targetBounds.maxZ - zInset};
    Vec3 closest = null;
    double closestDistanceSquared = Double.MAX_VALUE;
    for (double x : xSamples) {
      for (double y : ySamples) {
        for (double z : zSamples) {
          Vec3 candidate = new Vec3(x, y, z);
          double distanceSquared = candidate.distanceToSqr(origin);
          if (distanceSquared < closestDistanceSquared && contains(candidate)) {
            closest = candidate;
            closestDistanceSquared = distanceSquared;
          }
        }
      }
    }
    return Optional.ofNullable(closest);
  }

  private static AABB createBounds(Vec3 origin, Vec3 end, Vec3 direction, double baseRadius) {
    double extentX = baseRadius * Math.sqrt(Math.max(0.0, 1.0 - direction.x * direction.x));
    double extentY = baseRadius * Math.sqrt(Math.max(0.0, 1.0 - direction.y * direction.y));
    double extentZ = baseRadius * Math.sqrt(Math.max(0.0, 1.0 - direction.z * direction.z));
    return new AABB(
        Math.min(origin.x, end.x - extentX),
        Math.min(origin.y, end.y - extentY),
        Math.min(origin.z, end.z - extentZ),
        Math.max(origin.x, end.x + extentX),
        Math.max(origin.y, end.y + extentY),
        Math.max(origin.z, end.z + extentZ));
  }
}
