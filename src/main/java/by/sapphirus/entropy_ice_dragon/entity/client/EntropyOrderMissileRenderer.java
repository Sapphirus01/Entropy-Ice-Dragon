package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyOrderMissileEntity;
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

public class EntropyOrderMissileRenderer extends EntityRenderer<EntropyOrderMissileEntity> {
  private static final int CRYSTAL_TINT = 0xE6FFFFFF;
  private static final float MODEL_SCALE = 1.7F;
  private final EntropyOrderMissileModel model;

  public EntropyOrderMissileRenderer(EntityRendererProvider.Context context) {
    super(context);
    this.model =
        new EntropyOrderMissileModel(context.bakeLayer(EntropyOrderMissileModel.LAYER_LOCATION));
  }

  @Override
  public void render(
      EntropyOrderMissileEntity entity,
      float entityYaw,
      float partialTicks,
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight) {
    poseStack.pushPose();

    if (!entity.isGrounded()) {
      // 首先旋转到面对速度方向
      Vec3 velocity = entity.getDeltaMovement();
      if (velocity.lengthSqr() > 0) { // 如果有速度
        // 计算朝向速度方向的旋转
        double yaw = Math.atan2(velocity.x, velocity.z); // 水平角度(绕Y轴旋转)
        double pitch = Math.asin(velocity.y / velocity.length()); // 垂直角度(绕X轴旋转)

        // 应用 偏航(绕Y轴旋转) 和 俯仰(绕X轴旋转)
        poseStack.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(yaw)));
        poseStack.mulPose(Axis.XP.rotationDegrees((float) -Math.toDegrees(pitch)));

        // 然后绕前进方向（现在是Z轴）旋转
        poseStack.mulPose(Axis.ZP.rotationDegrees(entity.getRenderingRotation() * 5f));
      }
    } else {
      poseStack.mulPose(Axis.YP.rotationDegrees(entity.groundedOffset.y));
      poseStack.mulPose(Axis.XP.rotationDegrees(entity.groundedOffset.x));
    }
    float visualScale =
        MODEL_SCALE
            * DragonVisualScale.modelRelativeTo(
                entity.getOwner(), DragonVisualScale.SCALE_AT_GROWTH_50);
    poseStack.scale(visualScale, visualScale, visualScale);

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
      @NotNull EntropyOrderMissileEntity entropyOrderMissileEntity) {
    return Entropy_ice_dragon.addonId(
        "textures/entity/entropy_order_missile/entropy_order_missile.png");
  }
}
