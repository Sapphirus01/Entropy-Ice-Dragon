package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class EntropyIcicleRenderer extends EntityRenderer<EntropyIcicleEntity> {
  private static final float MODEL_SCALE = 1.6F;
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

    Vec3 velocity = entity.getDeltaMovement();
    if (velocity.lengthSqr() > 0.0) {
      double yaw = Math.atan2(velocity.x, velocity.z);
      double pitch = Math.asin(velocity.y / velocity.length());
      poseStack.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(yaw)));
      poseStack.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(pitch)));
      poseStack.mulPose(Axis.ZP.rotationDegrees(entity.getRenderingRotation() * 5.0F));
    }
    poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);

    VertexConsumer vertexConsumer =
        ItemRenderer.getFoilBufferDirect(
            buffer, this.model.renderType(this.getTextureLocation(entity)), false, false);
    this.model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY);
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
