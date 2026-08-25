package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyOrderMissileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

public class EntropyOrderMissileModel extends EntityModel<EntropyOrderMissileEntity> {
  // This layer location should be baked with EntityRendererProvider.Context in the entity renderer
  // and passed into this model's constructor
  public static final ModelLayerLocation LAYER_LOCATION =
      new ModelLayerLocation(Entropy_ice_dragon.addonId("entropy_order_missile"), "main");
  private final ModelPart bb_main;

  public EntropyOrderMissileModel(ModelPart root) {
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
                .addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(0, 14)
                .addBox(-1.5F, -1.5F, 5.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(12, 14)
                .addBox(-0.5F, -0.5F, 8.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(18, 0)
                .addBox(-1.5F, -1.5F, -7.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(18, 10)
                .addBox(-4.0F, -0.5F, -7.5F, 8.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(18, 15)
                .addBox(-0.5F, -4.0F, -7.5F, 1.0F, 8.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 22)
                .addBox(-3.0F, -0.5F, -1.0F, 6.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(0, 27)
                .addBox(-0.5F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)),
            PartPose.ZERO);

    bb_main.addOrReplaceChild(
        "entropy_ring",
        CubeListBuilder.create()
            .texOffs(18, 25)
            .addBox(-3.0F, -0.5F, -1.25F, 6.0F, 1.0F, 2.5F, new CubeDeformation(0.0F)),
        PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, (float) (Math.PI / 4.0)));

    return LayerDefinition.create(meshdefinition, 64, 64);
  }

  @Override
  public void setupAnim(
      EntropyOrderMissileEntity entity,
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
