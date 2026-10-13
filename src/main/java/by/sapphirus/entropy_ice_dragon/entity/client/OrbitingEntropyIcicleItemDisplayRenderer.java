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

public class OrbitingEntropyIcicleItemDisplayRenderer extends DisplayRenderer.ItemDisplayRenderer {
  private static final float MODEL_SCALE = 1.44F;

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
      if (entity instanceof OrbitingEntropyIcicleItemDisplayEntity orbitingDisplay) {
        modelScale *= orbitingDisplay.refillScale(partialTick);
        if (modelScale <= 0.001F) {
          return;
        }
      }
      poseStack.scale(modelScale, modelScale, modelScale);
      // The item mesh points along local +Y; the display entity faces along local +Z.
      poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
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
    return DragonVisualScale.icicleModelScale(owner);
  }
}
