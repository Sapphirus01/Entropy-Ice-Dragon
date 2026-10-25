package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.client.event.EntropyIceAvatarVisualEvent;
import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.entity.client.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public class EIDEntityRenderersEvent {
  // 注册渲染器（不是注册图层定义）
  @SubscribeEvent
  public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
    event.registerEntityRenderer(EIDEntities.ENTROPY_ICICLE.get(), EntropyIcicleRenderer::new);
    event.registerEntityRenderer(
        EIDEntities.ENTROPY_ORDER_MISSILE.get(), EntropyOrderMissileRenderer::new);
    event.registerEntityRenderer(
        EIDEntities.ORBITING_ENTROPY_ICICLE_ITEM_DISPLAY.get(),
        OrbitingEntropyIcicleItemDisplayRenderer::new);
    event.registerEntityRenderer(
        EIDEntities.ORBITING_ENTROPY_ICE_SCALE_ITEM_DISPLAY.get(),
        OrbitingEntropyIceScaleItemDisplayRenderer::new);
    event.registerEntityRenderer(
        EIDEntities.ORBITING_ENTROPY_ORDER_MISSILE_ITEM_DISPLAY.get(),
        OrbitingEntropyOrderMissileItemDisplayRenderer::new);
    event.registerEntityRenderer(
        EIDEntities.ORBITING_MIRROR_IMAGE_ITEM_DISPLAY.get(),
        OrbitingMirrorImageItemDisplayRenderer::new);
    event.registerEntityRenderer(
        EIDEntities.ENTROPY_AREA_DRAGON_PROJECTION.get(), EntropyAreaDragonProjectionRenderer::new);
    event.registerEntityRenderer(
        EIDEntities.ENTROPY_LIVING_PROJECTION.get(), EntropyLivingProjectionRenderer::new);
  }

  // 如果有自定义模型需要注册图层定义
  @SubscribeEvent
  public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
    event.registerLayerDefinition(
        EntropyIcicleModel.LAYER_LOCATION, EntropyIcicleModel::createBodyLayer);
    event.registerLayerDefinition(
        EntropyOrderMissileModel.LAYER_LOCATION, EntropyOrderMissileModel::createBodyLayer);
  }

  @SubscribeEvent
  public static void addLayers(EntityRenderersEvent.AddLayers event) {
    EntropyIceAvatarVisualEvent.initializeRenderer(event.getContext());
    EntropyTimelineCrystalRenderer.initialize(event.getContext());
  }
}
