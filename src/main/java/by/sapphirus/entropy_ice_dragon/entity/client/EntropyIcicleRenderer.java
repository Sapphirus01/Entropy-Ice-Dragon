package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class EntropyIcicleRenderer extends EntityRenderer<EntropyIcicleEntity> {
  private static final ResourceLocation NORMAL_TEXTURE =
      Entropy_ice_dragon.addonId("textures/entity/entropy_icicle/entropy_icicle.png");
  private static final ResourceLocation CHAOS_TEXTURE =
      Entropy_ice_dragon.addonId("textures/entity/entropy_icicle/entropy_chaos_icicle.png");
  private final ItemRenderer itemRenderer;
  private final ModelManager modelManager;

  public EntropyIcicleRenderer(EntityRendererProvider.Context context) {
    super(context);
    this.itemRenderer = context.getItemRenderer();
    this.modelManager = context.getModelManager();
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
    Vec3 offset = entity.getRenderOffset(partialTicks);
    poseStack.translate(offset.x, offset.y, offset.z);

    // 缩放效果
    float scale = entity.getScale(partialTicks);
    poseStack.scale(scale, scale, scale);

    Vec3 direction = entity.getVisualDirection(partialTicks);
    if (direction.lengthSqr() > 0.0) {
      double yaw = Math.atan2(direction.x, direction.z);
      double horizontalLength = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
      double pitch = -Math.atan2(direction.y, horizontalLength);
      poseStack.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(yaw)));
      poseStack.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(pitch)));
      if (!entity.isPreparing()) {
        poseStack.mulPose(
            Axis.ZP.rotationDegrees(entity.getRenderingRotation(partialTicks) * 5.0F));
      }
    }
    float ownerScale =
        DragonVisualScale.icicleModelRelativeTo(
            entity.getOwner(), DragonVisualScale.SCALE_AT_GROWTH_70);
    // Each resource already has its own width/length; only dragon growth scales it here.
    poseStack.scale(ownerScale, ownerScale, ownerScale);
    // The authored icicle points along +Y, while the projectile faces local +Z.
    poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
    EntropyProjectileModels.render(
        this.itemRenderer,
        this.modelManager,
        entity.getVisualVariant() == EntropyIcicleEntity.VisualVariant.CHAOS
            ? EntropyProjectileModels.CHAOS_ICICLE
            : EntropyProjectileModels.ICICLE,
        poseStack,
        buffer,
        packedLight);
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
