package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIcicleItemDisplayEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.Player;

public class OrbitingEntropyIcicleItemDisplayRenderer extends DisplayRenderer.ItemDisplayRenderer {
  private static final float MODEL_SCALE = 2.4F;

  public OrbitingEntropyIcicleItemDisplayRenderer(EntityRendererProvider.Context context) {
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
      float modelScale = MODEL_SCALE * ownerScale(entity);
      poseStack.scale(modelScale, modelScale, modelScale);
      super.renderInner(entity, renderState, poseStack, bufferSource, packedLight, partialTick);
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
    float scale = owner.getScale();
    return Float.isFinite(scale) && scale > 1.0F ? scale : 1.0F;
  }
}
