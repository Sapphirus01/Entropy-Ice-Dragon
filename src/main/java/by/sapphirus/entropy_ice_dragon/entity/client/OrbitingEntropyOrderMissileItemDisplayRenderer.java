package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyOrderMissileItemDisplayEntity;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Display;

public class OrbitingEntropyOrderMissileItemDisplayRenderer
    extends DisplayRenderer.ItemDisplayRenderer {
  private static final float MODEL_SCALE = 1.05F;

  public OrbitingEntropyOrderMissileItemDisplayRenderer(EntityRendererProvider.Context context) {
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
      float visualScale = MODEL_SCALE;
      if (entity instanceof OrbitingEntropyOrderMissileItemDisplayEntity orbitingDisplay) {
        visualScale *=
            DragonVisualScale.modelRelativeTo(
                orbitingDisplay.getTargetOwner(), DragonVisualScale.SCALE_AT_GROWTH_50);
      }
      poseStack.scale(visualScale, visualScale, visualScale);
      // The fragment mesh points along local +Y; the display entity faces along local +Z.
      poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
      super.renderInner(entity, renderState, poseStack, bufferSource, packedLight, partialTick);
    } finally {
      poseStack.popPose();
    }
  }
}
