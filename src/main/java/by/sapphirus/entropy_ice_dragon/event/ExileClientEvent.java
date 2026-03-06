package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.mixin.LivingEntityRendererMixin;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public class ExileClientEvent {

  // 判断实体是否有“放逐”效果
  private static boolean haveEffect(LivingEntity livingEntity) {
    return livingEntity != null && livingEntity.hasEffect(EIDEffects.EXILE_EFFECT);
  }

  // 完全隐身
  @SubscribeEvent
  public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
    LivingEntity livingEntity = event.getEntity();
    if (haveEffect(livingEntity)) {
      LivingEntityRenderer<?, ?> renderer = event.getRenderer();
      // 使用mixin的访问器获取layers
      List<RenderLayer<?, ?>> layers = ((LivingEntityRendererMixin) renderer).getLayers();
      // 创建新的渲染层列表，只保留要渲染的基础层
      List<RenderLayer<?, ?>> newLayers = new ArrayList<>();
      for (RenderLayer<?, ?> layer : layers) {
        if (isEssential(layer)) {
          newLayers.add(layer);
        }
      }
      // 设置新列表
      ((LivingEntityRendererMixin) renderer).setLayers(newLayers);
    }
  }

  // 排除所有不需要的渲染层
  private static boolean isEssential(RenderLayer<?, ?> layer) {
    String layerClassName = layer.getClass().getName();
    return !(layer instanceof HumanoidArmorLayer<?, ?, ?>)
        && // 盔甲
        !(layer instanceof ItemInHandLayer<?, ?>)
        && // 手持物品
        !(layer instanceof ArrowLayer<?, ?>)
        && // 箭矢
        !(layer instanceof CapeLayer)
        && // 披风
        !(layer instanceof ElytraLayer<?, ?>)
        && // 鞘翅
        !layerClassName.contains("Fire")
        && // 火焰
        !layerClassName.contains("StuckInBody"); // 身上的箭
  }
}
