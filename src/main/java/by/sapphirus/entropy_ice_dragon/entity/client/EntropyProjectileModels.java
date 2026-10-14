package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Resource-backed projectile models with separate opaque and translucent render passes. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyProjectileModels {
  static final ModelResourceLocation ICICLE = model("entropy_icicle");
  static final ModelResourceLocation CHAOS_ICICLE = model("entropy_chaos_icicle");
  static final ModelResourceLocation ORDER_MISSILE = model("entropy_order_missile");
  private static final ModelResourceLocation ORDER_FRAGMENT =
      ModelResourceLocation.standalone(Entropy_ice_dragon.addonId("item/entropy_order_fragment"));

  private EntropyProjectileModels() {}

  private static ModelResourceLocation model(String name) {
    return ModelResourceLocation.standalone(Entropy_ice_dragon.addonId("entity/" + name));
  }

  @SubscribeEvent
  public static void registerModels(ModelEvent.RegisterAdditional event) {
    event.register(ICICLE);
    event.register(CHAOS_ICICLE);
    event.register(ORDER_MISSILE);
    event.register(ORDER_FRAGMENT);
  }

  /** Uses the same baked mesh for the charge and the flying projectile. */
  public static void renderOrderCharge(
      ItemRenderer itemRenderer,
      ModelManager modelManager,
      boolean fragment,
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight) {
    render(
        itemRenderer,
        modelManager,
        fragment ? ORDER_FRAGMENT : ORDER_MISSILE,
        poseStack,
        buffer,
        packedLight);
  }

  static void render(
      ItemRenderer itemRenderer,
      ModelManager modelManager,
      ModelResourceLocation location,
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight) {
    // Resolve after resource reloads instead of retaining an obsolete baked model.
    BakedModel model = modelManager.getModel(location);
    poseStack.pushPose();
    try {
      // OBJ units are blocks, with the authored pivot at the item-model center.
      // Draw the resource directly, without applying inventory/display transforms.
      poseStack.translate(-0.5F, -0.5F, -0.5F);
      for (BakedModel pass : model.getRenderPasses(ItemStack.EMPTY, true)) {
        for (var renderType : pass.getRenderTypes(ItemStack.EMPTY, true)) {
          itemRenderer.renderModelLists(
              pass,
              ItemStack.EMPTY,
              packedLight,
              OverlayTexture.NO_OVERLAY,
              poseStack,
              buffer.getBuffer(renderType));
        }
      }
    } finally {
      poseStack.popPose();
    }
  }
}
