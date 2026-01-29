// 文件：TimeStopInteractHandler.java
package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, bus = EventBusSubscriber.Bus.GAME)
public class TimeStopInteractEvent {

    // 检查实体是否有时停效果
    private static boolean hasTimeStop(net.minecraft.world.entity.LivingEntity entity) {
        return entity != null && entity.hasEffect(EIDEffects.TIMESTOP_EFFECT);
    }

    // === 禁止玩家破坏方块 ===
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (hasTimeStop(event.getEntity())) {
            event.setCanceled(true);
            // 可选：播放一个提示音效
        }
    }

    // === 禁止玩家放置方块 ===
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (hasTimeStop(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    // === 禁止玩家与实体交互（喂食、上鞍等）===
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        // 如果玩家有时停，或者被点击的实体有时停，都取消交互
        if (hasTimeStop(event.getEntity()) || hasTimeStop((LivingEntity) event.getTarget())) {
            event.setCanceled(true);
        }
    }

    // === 禁止生物被喂食（针对有时停的生物）===
    @SubscribeEvent
    public static void onAnimalInteract(AnimalTameEvent event) {
        // 这个事件在玩家右键动物时触发（喂食等）
        if (hasTimeStop(event.getAnimal())) {
            event.setCanceled(true);
        }
    }

    // === 禁止生物繁殖 ===
    @SubscribeEvent
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        // 检查父代或母代是否有时停效果
        if (hasTimeStop(event.getParentA()) || hasTimeStop(event.getParentB())) {
            event.setCanceled(true);
        }
    }
}