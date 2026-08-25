package by.sapphirus.entropy_ice_dragon.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Display;

public class OrbitingEntropyOrderMissileItemDisplayRenderer
    extends DisplayRenderer.ItemDisplayRenderer {
  private static final float MODEL_SCALE = 1.25F;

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
      poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
      // The fragment mesh points along local +Y; the display entity faces along local +Z.
      poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
      super.renderInner(entity, renderState, poseStack, bufferSource, packedLight, partialTick);
    } finally {
      poseStack.popPose();
    }
  }
}
