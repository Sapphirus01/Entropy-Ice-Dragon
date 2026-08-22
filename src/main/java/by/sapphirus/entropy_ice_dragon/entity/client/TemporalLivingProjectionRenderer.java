package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.mixin.LivingEntityRendererInvoker;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Draws only the biological model of a living entity, without equipment or ordinary layers. */
public final class TemporalLivingProjectionRenderer {
  @SuppressWarnings({"rawtypes", "unchecked"})
  public void render(
      LivingEntity entity,
      float capturedBodyYaw,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      float projectionScale,
      int color) {
    EntityRenderer<?> entityRenderer =
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
    if (!(entityRenderer instanceof LivingEntityRenderer renderer)) {
      return;
    }

    EntityModel model = renderer.getModel();
    boolean riding =
        entity.isPassenger() && entity.getVehicle() != null && entity.getVehicle().shouldRiderSit();
    model.attackTime = entity.getAttackAnim(partialTick);
    model.riding = riding;
    model.young = entity.isBaby();

    float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
    float relativeHeadYaw = Mth.wrapDegrees(headYaw - capturedBodyYaw);
    float headPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
    float limbAmount = riding || !entity.isAlive() ? 0.0F : entity.walkAnimation.speed(partialTick);
    float limbSwing =
        riding || !entity.isAlive() ? 0.0F : entity.walkAnimation.position(partialTick);
    if (entity.isBaby()) {
      limbSwing *= 3.0F;
    }
    limbAmount = Math.min(limbAmount, 1.0F);

    LivingEntityRendererInvoker invoker = (LivingEntityRendererInvoker) renderer;
    float ageInTicks = invoker.entropyIceDragon$getBob(entity, partialTick);
    model.prepareMobModel(entity, limbSwing, limbAmount, partialTick);
    model.setupAnim(entity, limbSwing, limbAmount, ageInTicks, relativeHeadYaw, headPitch);

    poseStack.pushPose();
    try {
      float entityScale = entity.getScale();
      poseStack.scale(
          entityScale * projectionScale,
          entityScale * projectionScale,
          entityScale * projectionScale);
      invoker.entropyIceDragon$setupRotations(
          entity, poseStack, ageInTicks, capturedBodyYaw, partialTick, entityScale);
      poseStack.scale(-1.0F, -1.0F, 1.0F);
      invoker.entropyIceDragon$scale(entity, poseStack, partialTick);
      poseStack.translate(0.0F, -1.501F, 0.0F);
      model.renderToBuffer(
          poseStack,
          bufferSource.getBuffer(
              RenderType.itemEntityTranslucentCull(renderer.getTextureLocation(entity))),
          LightTexture.FULL_BRIGHT,
          OverlayTexture.NO_OVERLAY,
          color);
    } finally {
      poseStack.popPose();
    }
  }
}
