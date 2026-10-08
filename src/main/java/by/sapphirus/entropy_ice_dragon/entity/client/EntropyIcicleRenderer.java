package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class EntropyIcicleRenderer extends EntityRenderer<EntropyIcicleEntity> {
  private static final int CRYSTAL_TINT = 0xE6FFFFFF;
  private static final float NORMAL_WIDTH_SCALE = 1.0F;
  private static final float NORMAL_LENGTH_SCALE = 1.0F;
  private static final float CHAOS_WIDTH_SCALE = 0.82F;
  // The shared layer is 24 units long; the chaos variant is 28 units long.
  private static final float CHAOS_LENGTH_SCALE = 28.0F / 24.0F;
  private static final ResourceLocation NORMAL_TEXTURE =
      Entropy_ice_dragon.addonId("textures/entity/entropy_icicle/entropy_icicle.png");
  private static final ResourceLocation CHAOS_TEXTURE =
      Entropy_ice_dragon.addonId("textures/entity/entropy_icicle/entropy_chaos_icicle.png");
  private final EntropyIcicleModel model;

  public EntropyIcicleRenderer(EntityRendererProvider.Context context) {
    super(context);
    this.model = new EntropyIcicleModel(context.bakeLayer(EntropyIcicleModel.LAYER_LOCATION));
  }

  @Override
  public void render(
      EntropyIcicleEntity entity,
      float entityYaw,
      float partialTicks,
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight) {
    poseStack.pushPose();

    // 缩放效果
    if (entity.isGrowing()) {
      float scale = entity.getScale();
      poseStack.scale(scale, scale, scale);
    }

    Vec3 direction = entity.getVisualDirection();
    if (direction.lengthSqr() > 0.0) {
      double yaw = Math.atan2(direction.x, direction.z);
      double horizontalLength = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
      double pitch = -Math.atan2(direction.y, horizontalLength);
      poseStack.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(yaw)));
      poseStack.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(pitch)));
      if (!entity.isGrowing()) {
        poseStack.mulPose(Axis.ZP.rotationDegrees(entity.getRenderingRotation() * 5.0F));
      }
    }
    float ownerScale =
        DragonVisualScale.icicleModelRelativeTo(
            entity.getOwner(), DragonVisualScale.SCALE_AT_GROWTH_70);
    if (entity.getVisualVariant() == EntropyIcicleEntity.VisualVariant.CHAOS) {
      poseStack.scale(
          CHAOS_WIDTH_SCALE * ownerScale,
          CHAOS_WIDTH_SCALE * ownerScale,
          CHAOS_LENGTH_SCALE * ownerScale);
    } else {
      poseStack.scale(
          NORMAL_WIDTH_SCALE * ownerScale,
          NORMAL_WIDTH_SCALE * ownerScale,
          NORMAL_LENGTH_SCALE * ownerScale);
    }

    VertexConsumer vertexConsumer =
        ItemRenderer.getFoilBufferDirect(
            buffer, RenderType.entityTranslucent(this.getTextureLocation(entity)), false, false);
    this.model.renderToBuffer(
        poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, CRYSTAL_TINT);
    poseStack.popPose();
    super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
  }

  @Override
  public @NotNull ResourceLocation getTextureLocation(
      @NotNull EntropyIcicleEntity entropyIcicleEntity) {
    return entropyIcicleEntity.getVisualVariant() == EntropyIcicleEntity.VisualVariant.CHAOS
        ? CHAOS_TEXTURE
        : NORMAL_TEXTURE;
  }
}
