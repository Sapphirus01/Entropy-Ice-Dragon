package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.ExileEffect;
import by.sapphirus.entropy_ice_dragon.mixin.LivingEntityRendererMixin;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class ExileEvent {

    // 判断实体是否有“放逐”效果  // “static（静态的）”非常重要，静态方法才能直接调用（或类名调用）
    private static boolean haveEffect(LivingEntity livingEntity) {
        if (livingEntity != null && livingEntity.hasEffect(EIDEffects.EXILE_EFFECT)) {
            return true;
        }
        else return false;
    }

    // 禁止受伤
    @SubscribeEvent
    public static void noDamage(LivingDamageEvent.Pre event) {
        LivingEntity livingEntity = event.getEntity();
        if (haveEffect(livingEntity)) {
            event.setNewDamage(0);
        }
    }

    // 禁止交互方块
    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        LivingEntity livingEntity = event.getEntity();
        if (haveEffect(livingEntity)) {
            event.setCanceled(true);
        }
    }

    // 禁止挖掘方块
    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        LivingEntity livingEntity = event.getEntity();
        if (haveEffect(livingEntity)) {
            event.setCanceled(true);
        }
    }

    // 禁止交互
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        LivingEntity livingEntity = event.getEntity();
        if (haveEffect(livingEntity)) {
            event.setCanceled(true);
        }
    }

    // 无法选中
    @SubscribeEvent
    public static void onAttackTarget(LivingChangeTargetEvent event) {
        LivingEntity livingEntity = event.getEntity();
        if (haveEffect(livingEntity)) {
            event.setCanceled(true);
        }
    }

    // 禁止攻击
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        LivingEntity livingEntity = event.getEntity();
        if (haveEffect(livingEntity)) {
            event.setCanceled(true);
        }
    }

    // 完全隐身
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?,?> event) {
        LivingEntity livingEntity = event.getEntity();
        if (haveEffect(livingEntity)) {
            LivingEntityRenderer<?,?> renderer = event.getRenderer();
            // 使用mixin的访问器获取layers
            List<RenderLayer<?,?>> layers = ((LivingEntityRendererMixin) renderer).getLayers();
            // 创建新的渲染层列表，只保留要渲染的基础层
            List<RenderLayer<?,?>> newLayers = new ArrayList<>();
            for (RenderLayer<?,?> layer : layers) {
                if (isEssential(layer)) {
                    newLayers.add(layer);
                }
            }
            // 设置新列表
            ((LivingEntityRendererMixin) renderer).setLayers(newLayers);
        }
    }

    // 排除所有不需要的渲染层
    private static boolean isEssential(RenderLayer<?,?> layer) {
        String layerClassName = layer.getClass().getName();
        return !(layer instanceof HumanoidArmorLayer<?,?,?>) && // 盔甲
                !(layer instanceof ItemInHandLayer<?,?>) && // 手持物品
                !(layer instanceof ArrowLayer<?,?>) && // 箭矢
                !(layer instanceof CapeLayer) && // 披风
                !(layer instanceof ElytraLayer<?,?>) && // 鞘翅
                !layerClassName.contains("Fire") && // 火焰
                !layerClassName.contains("StuckInBody"); // 身上的箭
    }
}
