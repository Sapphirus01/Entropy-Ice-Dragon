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

    PartDefinition bb_main =
        partdefinition.addOrReplaceChild(
            "bb_main",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-1.5F, -1.5F, -4.0F, 3.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(0, 12)
                .addBox(-1.0F, -1.0F, 4.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(10, 12)
                .addBox(-0.5F, -0.5F, 7.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(16, 0)
                .addBox(-2.0F, -2.0F, -6.0F, 4.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(16, 12)
                .addBox(-4.0F, -0.5F, -5.5F, 8.0F, 1.0F, 3.5F, new CubeDeformation(0.0F))
                .texOffs(16, 17)
                .addBox(-0.5F, -4.0F, -5.5F, 1.0F, 8.0F, 3.5F, new CubeDeformation(0.0F))
                .texOffs(0, 20)
                .addBox(-2.5F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 24)
                .addBox(-0.5F, -2.5F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.ZERO);

    bb_main.addOrReplaceChild(
        "entropy_collar",
        CubeListBuilder.create()
            .texOffs(14, 24)
            .addBox(-2.5F, -0.5F, -1.0F, 5.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)),
        PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, (float) (Math.PI / 4.0)));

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
