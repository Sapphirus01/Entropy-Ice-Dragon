package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIceScaleEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

// 关键注解：告诉NeoForge这个类需要订阅事件
// modid：你的模组ID
// bus：事件总线类型，GAME总线用于游戏逻辑相关事件
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, bus = EventBusSubscriber.Bus.GAME)

public class EffectRemoveEvent {
    // 关键注解：标记这是一个事件处理方法

    // 调试
    private static final Logger LOGGER = LogManager.getLogger();

    // 比对id的常量
    private static final net.minecraft.resources.ResourceLocation TIMESTOP_ID =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_stop");

    private static final net.minecraft.resources.ResourceLocation ENTROPYICESCALE_ID =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "entropy_ice_scale");

    @SubscribeEvent
    public static void Expired(MobEffectEvent.Expired event) {
        // 1. 检查被移除的效果是否是我们自定义的“时停”效果
        // 使用 equals() 比较对象，确保准确

        // 错误示例：if (event.getEffectInstance().equals(EIDEffects.TIMESTOP_EFFECT.value()))
        // 类型混淆：event.getEffectInstance()方法返回的是 MobEffectInstance 对象，是“效果的一个具体实例”
        // 而EIDEffects.TIMESTOP_EFFECT.value()方法取出的是 MobEffect 对象，是 “效果的定义或蓝图”


        // 正确写法：比较效果的唯一标识符（模组ID和路径（效果id））
        if (event.getEffectInstance() != null &&
                event.getEffectInstance().getEffect().getKey().location().equals(TIMESTOP_ID)) { // 注意：EIDEffects 是你的效果注册类
            // 2. 获取受到影响的实体
            var entity = event.getEntity();

            // 3. 恢复所有在 applyEffectTick 中修改过的、不会自动恢复的状态
            entity.setNoGravity(false); // 恢复重力

            if (entity instanceof Mob mob){
                mob.setNoAi(false);      // 恢复AI（如果你在效果中禁用了的话）
            }

            // 4. 清除发光效果
            // 用的是实体.setGlowingTag()，ai给的方法有误
            entity.setGlowingTag(false);

            // 5. （可选）清除我们为锁定旋转而存储的数据
            // 如果采用了上面 WeakHashMap 的方案，这里需要移除对应实体
            // TimeStopEffect.FROZEN_ROTATIONS.remove(entity);

            // LOGGER.info("成功识别为时停效果，正在为 {} 恢复状态", event.getEntity().getName().getString());



            //entity.sendSystemMessage(Component.literal("成功识别为时停效果，正在恢复状态"));
            //LOGGER.debug("成功识别为时停效果，正在恢复状态");
        }

        if (event.getEffectInstance() != null &&
                event.getEffectInstance().getEffect().getKey().location().equals(ENTROPYICESCALE_ID)) {

            var entity = event.getEntity();

            entity.setHealth(EntropyIceScaleEffect.health);
            entity.setAbsorptionAmount(EntropyIceScaleEffect.absorption);

            if (entity instanceof Player player) {
                player.getFoodData().setFoodLevel(EntropyIceScaleEffect.foodLevel);
                player.getFoodData().setSaturation(EntropyIceScaleEffect.saturation);
            }
        }
    }
}


//package by.sapphirus.entropy_ice_dragon.event;
//
//import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
//import net.minecraft.resources.ResourceLocation;
//import net.minecraft.world.entity.Mob;
//import net.minecraft.world.entity.player.Player;
//import net.minecraft.world.scores.PlayerTeam;
//import net.minecraft.world.scores.Scoreboard;
//import net.neoforged.bus.api.SubscribeEvent;
//import net.neoforged.fml.common.EventBusSubscriber;
//import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
//import org.apache.logging.log4j.LogManager;
//import org.apache.logging.log4j.Logger;
//
//@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, bus = EventBusSubscriber.Bus.GAME)
//public class EffectRemoveEvent {
//
//    // 1. 定义你的效果ID（最可靠的识别方式）
//    private static final ResourceLocation TIMESTOP_ID =
//            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_stop");
//
//    // 2. 定义发光队伍名称（必须和效果类中添加队伍时一致）
//    private static final String GLOW_TEAM_NAME = "eid_timestop_glow";
//
//    // 3. 日志记录器
//    private static final Logger LOGGER = LogManager.getLogger();
//
//    // 方法名建议使用小写开头，更符合Java规范，但这不是错误根源
//    @SubscribeEvent
//    public static void onEffectExpired(MobEffectEvent.Expired event) {
//        // 安全防护：获取效果实例
//        var effectInstance = event.getEffectInstance();
//        if (effectInstance == null) {
//            return;
//        }
//
//        // === 核心修正：通过ResourceLocation比较效果 ===
//        // 从效果实例中取出效果对象，再获取其注册表ID
//        ResourceLocation removedEffectId = effectInstance.getEffect().getKey().location();
//
//        // 使用定义好的ID进行比较
//        if (TIMESTOP_ID.equals(removedEffectId)) {
//            var entity = event.getEntity();
//
//            // 首先在控制台打印日志，这是最可靠的调试方式
//            LOGGER.info(">>>> 检测到时停效果移除，实体: {}", entity.getName().getString());
//
//            // 1. 恢复重力
//            entity.setNoGravity(false);
//
//            // 2. 恢复AI（针对Mob类实体）
//            if (entity instanceof Mob mob) {
//                mob.setNoAi(false);
//                LOGGER.debug("  已恢复AI");
//            }
//
//            // 3. 关闭发光轮廓 (修正了方法名)
//            entity.setGlowingTag(false);
//
//            // 4. 将实体从发光队伍中移除（服务端执行）
//            if (!entity.level().isClientSide()) {
//                Scoreboard scoreboard = entity.level().getScoreboard();
//                PlayerTeam glowTeam = scoreboard.getPlayerTeam(GLOW_TEAM_NAME);
//                if (glowTeam != null) {
//                    scoreboard.removePlayerFromTeam(entity.getScoreboardName(), glowTeam);
//                    LOGGER.debug("  已从发光队伍移除");
//                }
//            }
//
//            // 5. （可选）给玩家发送游戏内提示
//            if (entity instanceof Player player) {
//                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("时停效果已结束。"));
//            }
//
//            LOGGER.info(">>>> 状态恢复完成");
//        } else {
//            // 可选：查看其他被移除的效果，用于调试
//            LOGGER.debug("其他效果被移除: {}", removedEffectId);
//        }
//    }
//}