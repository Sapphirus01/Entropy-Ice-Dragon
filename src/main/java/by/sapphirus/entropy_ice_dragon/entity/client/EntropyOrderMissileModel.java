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
                .texOffs(2, 7)
                .addBox(-1.5F, -4.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(4, 0)
                .addBox(-1.0F, -6.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(4, 0)
                .addBox(-1.0F, 4.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI * 0.5), 0.0F, 0.0F));

    return LayerDefinition.create(meshdefinition, 16, 16);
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
