package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIceScaleItemDisplayEntity;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Display;

public class OrbitingEntropyIceScaleItemDisplayRenderer
    extends DisplayRenderer.ItemDisplayRenderer {

  public OrbitingEntropyIceScaleItemDisplayRenderer(EntityRendererProvider.Context context) {
    super(context);
  }

  @Override
  public void renderInner(
      Display.ItemDisplay entity,
      Display.ItemDisplay.ItemRenderState renderState,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight,
      float partialTick) {
    poseStack.pushPose();
    try {
      float visualScale = 1.0F;
      if (entity instanceof OrbitingEntropyIceScaleItemDisplayEntity orbitingDisplay) {
        visualScale =
            DragonVisualScale.lowGrowthModelRelativeTo(
                    orbitingDisplay.getTargetPlayer(), DragonVisualScale.SCALE_AT_GROWTH_70)
                * orbitingDisplay.appearanceScale(partialTick);
      }
      poseStack.scale(visualScale, visualScale, visualScale);
      super.renderInner(entity, renderState, poseStack, bufferSource, packedLight, partialTick);
    } finally {
      poseStack.popPose();
    }
  }
}
