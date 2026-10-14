package by.sapphirus.entropy_ice_dragon.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Frame-only correction for fixed-billboard displays; never advances entity or network state. */
final class OrbitingDisplayRenderTransforms {
  private OrbitingDisplayRenderTransforms() {}

  static void apply(
      PoseStack poseStack, Display entity, float partialTick, Vec3 position, Vec3 direction) {
    poseStack.translate(
        position.x - Mth.lerp(partialTick, entity.xOld, entity.getX()),
        position.y - Mth.lerp(partialTick, entity.yOld, entity.getY()),
        position.z - Mth.lerp(partialTick, entity.zOld, entity.getZ()));
    if (direction.lengthSqr() <= 1.0E-12) {
      return;
    }
    float yaw = (float) Math.atan2(direction.x, direction.z);
    float pitch = (float) -Math.atan2(direction.y, direction.horizontalDistance());
    Quaternionf interpolated =
        new Quaternionf()
            .rotationYXZ(
                -Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot()) * Mth.DEG_TO_RAD,
                Mth.lerp(partialTick, entity.xRotO, entity.getXRot()) * Mth.DEG_TO_RAD,
                0.0F);
    // DisplayRenderer applies its normal orientation next; replace it without mutating old angles.
    poseStack.mulPose(new Quaternionf().rotationYXZ(yaw, pitch, 0.0F).mul(interpolated.invert()));
  }
}
