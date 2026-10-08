package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

public class EntropyIcicleModel extends EntityModel<EntropyIcicleEntity> {
  // This layer location should be baked with EntityRendererProvider.Context in the entity renderer
  // and passed into this model's constructor
  public static final ModelLayerLocation LAYER_LOCATION =
      new ModelLayerLocation(Entropy_ice_dragon.addonId("entropy_icicle"), "main");
  private final ModelPart bb_main;

  public EntropyIcicleModel(ModelPart root) {
    this.bb_main = root.getChild("bb_main");
  }

  public static LayerDefinition createBodyLayer() {
    MeshDefinition meshdefinition = new MeshDefinition();
    PartDefinition partdefinition = meshdefinition.getRoot();

    // Same 24-unit, eight-stage silhouette as the editable entropy_icicle cube plan.
    // Item +Y maps to projectile +Z; the four swept ridges remain close to the root.
    PartDefinition bb_main =
        partdefinition.addOrReplaceChild(
            "bb_main",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-0.875F, -0.875F, -12.0F, 1.75F, 1.75F, 2.0F)
                .texOffs(16, 0)
                .addBox(-1.5F, -1.5F, -10.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(0, 8)
                .addBox(-1.25F, -1.25F, -7.0F, 2.5F, 2.5F, 6.0F)
                .texOffs(20, 8)
                .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(36, 8)
                .addBox(-0.75F, -0.75F, 4.0F, 1.5F, 1.5F, 3.5F)
                .texOffs(0, 17)
                .addBox(-0.5F, -0.5F, 7.5F, 1.0F, 1.0F, 2.5F)
                .texOffs(10, 17)
                .addBox(-0.25F, -0.25F, 10.0F, 0.5F, 0.5F, 1.25F)
                .texOffs(16, 17)
                .addBox(-0.125F, -0.125F, 11.25F, 0.25F, 0.25F, 0.75F)
                .texOffs(0, 20)
                .addBox(-0.25F, -1.45F, -7.0F, 0.5F, 0.25F, 6.5F)
                .texOffs(16, 20)
                .addBox(-0.25F, 1.2F, -7.0F, 0.5F, 0.25F, 6.5F)
                .texOffs(32, 20)
                .addBox(-1.45F, -0.25F, -7.0F, 0.25F, 0.5F, 6.5F)
                .texOffs(48, 20)
                .addBox(1.2F, -0.25F, -7.0F, 0.25F, 0.5F, 6.5F),
            PartPose.ZERO);

    float ridgeAngle = (float) (Math.PI / 8.0);
    bb_main.addOrReplaceChild(
        "left_swept_ridge",
        CubeListBuilder.create().texOffs(0, 32).addBox(-0.7F, -0.3F, 0.0F, 0.7F, 0.6F, 5.5F),
        PartPose.offsetAndRotation(-1.5F, 0.0F, -9.0F, 0.0F, ridgeAngle, 0.0F));
    bb_main.addOrReplaceChild(
        "right_swept_ridge",
        CubeListBuilder.create().texOffs(16, 32).addBox(0.0F, -0.3F, 0.0F, 0.7F, 0.6F, 5.5F),
        PartPose.offsetAndRotation(1.5F, 0.0F, -9.0F, 0.0F, -ridgeAngle, 0.0F));
    bb_main.addOrReplaceChild(
        "front_swept_ridge",
        CubeListBuilder.create().texOffs(32, 32).addBox(-0.3F, -0.7F, 0.0F, 0.6F, 0.7F, 5.5F),
        PartPose.offsetAndRotation(0.0F, -1.5F, -9.0F, -ridgeAngle, 0.0F, 0.0F));
    bb_main.addOrReplaceChild(
        "back_swept_ridge",
        CubeListBuilder.create().texOffs(48, 32).addBox(-0.3F, 0.0F, 0.0F, 0.6F, 0.7F, 5.5F),
        PartPose.offsetAndRotation(0.0F, 1.5F, -9.0F, ridgeAngle, 0.0F, 0.0F));

    return LayerDefinition.create(meshdefinition, 64, 64);
  }

  @Override
  public void setupAnim(
      EntropyIcicleEntity entity,
      float limbSwing,
      float limbSwingAmount,
      float ageInTicks,
      float netHeadYaw,
      float headPitch) {}

  @Override
  public void renderToBuffer(
      PoseStack poseStack,
      VertexConsumer vertexConsumer,
      int packedLight,
      int packedOverlay,
      int color) {
    bb_main.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
  }
}
