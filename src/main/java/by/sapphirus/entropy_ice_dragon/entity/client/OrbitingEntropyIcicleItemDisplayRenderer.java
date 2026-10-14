package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIcicleItemDisplayEntity;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class OrbitingEntropyIcicleItemDisplayRenderer extends DisplayRenderer.ItemDisplayRenderer {
  private static final float MODEL_SCALE = 1.44F;

  public OrbitingEntropyIcicleItemDisplayRenderer(EntityRendererProvider.Context context) {
    super(context);
  }

  @Override
  public void render(
      Display.ItemDisplay entity,
      float entityYaw,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight) {
    if (!(entity instanceof OrbitingEntropyIcicleItemDisplayEntity display)) {
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      return;
    }
    Vec3 position = display.renderOrbitPosition(partialTick);
    float frameTick = Math.clamp(partialTick, 0.0F, 1.0F);
    float refillScale = display.refillScale(frameTick - 1.0F);
    if (refillScale <= 0.001F) {
      return;
    }
    poseStack.pushPose();
    try {
      if (position != null) {
        OrbitingDisplayRenderTransforms.apply(
            poseStack, entity, frameTick, position, display.renderOrbitTangent(frameTick));
      }
      poseStack.scale(refillScale, refillScale, refillScale);
      super.render(entity, entityYaw, frameTick, poseStack, bufferSource, packedLight);
    } finally {
      poseStack.popPose();
    }
  }

  @Override
  public void renderInner(
      Display.ItemDisplay entity,
      Display.ItemDisplay.ItemRenderState renderState,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight,
      float interpolationProgress) {
    poseStack.pushPose();
    try {
      float modelScale = MODEL_SCALE * ownerScale(entity);
      poseStack.scale(modelScale, modelScale, modelScale);
      // The item mesh points along local +Y; the display entity faces along local +Z.
      poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
      super.renderInner(
          entity, renderState, poseStack, bufferSource, packedLight, interpolationProgress);
    } finally {
      poseStack.popPose();
    }
  }

  private static float ownerScale(Display.ItemDisplay entity) {
    if (!(entity instanceof OrbitingEntropyIcicleItemDisplayEntity orbitingDisplay)) {
      return 1.0F;
    }
    Player owner = orbitingDisplay.getTargetPlayer();
    if (owner == null || !owner.isAlive() || owner.isRemoved()) {
      return 1.0F;
    }
    return DragonVisualScale.icicleModelScale(owner);
  }
}
