package by.sapphirus.entropy_ice_dragon.effect;

import net.minecraft.ChatFormatting;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;

import javax.annotation.Nullable;
import java.util.WeakHashMap;

// TimeStop类 - 自定义的"时停"状态效果
// 继承自Minecraft的状态效果基类
public class TimeStopEffect extends MobEffect {

//    // 用一个WeakHashMap来存储实体和它们被冻结时的初始旋转，避免内存泄漏
//    private static final WeakHashMap<LivingEntity, FrozenRotation> FROZEN_ROTATIONS = new WeakHashMap<>();
//
//    @Override
//    public void onEffectStarted(LivingEntity livingEntity, int amplifier) {
//        super.onEffectStarted(livingEntity, amplifier);
//        // 效果开始时，记录实体的初始旋转
//        FROZEN_ROTATIONS.put(livingEntity, new FrozenRotation(livingEntity.getYRot(), livingEntity.getXRot()));
//    }

    // 构造函数
    // @param category 效果分类（正面/负面/中性）
    // @param color 效果粒子和GUI显示的颜色（十六进制RGB）
    public TimeStopEffect(MobEffectCategory category, int color) {
        // 调用父类构造函数，传递类别和颜色
        super(category, color);
    }

    // 每刻应用效果的方法
    // 在拥有该效果的实体上每游戏刻调用一次
    // @param livingEntity 受效果影响的实体
    // @param amplifier 效果强度等级（0为基础等级）
    // @return boolean 表示效果是否成功应用
    @Override
    public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
        // 阻止跳跃
        livingEntity.setJumping(false);

        // 设置无重力
        // livingEntity.setNoGravity(false);
        // 立即停止所有垂直运动
        Vec3 motion = livingEntity.getDeltaMovement();
        livingEntity.setDeltaMovement(Vec3.ZERO);

//        // 锁定旋转角度
//        livingEntity.setYRot(livingEntity.yRotO);  // 锁定水平旋转
//        livingEntity.setXRot(livingEntity.xRotO);  // 锁定垂直旋转
//        livingEntity.yHeadRot = livingEntity.yHeadRotO; // 特别锁定头部旋转
//        livingEntity.yBodyRot = livingEntity.yBodyRotO; // 锁定身体旋转

        // === 停止AI ===
        if (livingEntity instanceof Mob mob) {

            mob.setXRot(livingEntity.xRotO);
            mob.setYRot(livingEntity.yRotO);
            // 1. 禁用AI（停止自主移动、攻击等）
            mob.setNoAi(true);

            // 2. 强制停止当前所有动作
            mob.setAggressive(false);  // 停止攻击状态
            mob.setTarget(null);       // 清除攻击目标

            // 3. 对于可驯服动物，防止被驯服
            if (mob instanceof TamableAnimal tamable) {
                tamable.setOrderedToSit(false);  // 防止坐下状态
            }

            // 4. 停止使用物品（如果有）
            mob.stopUsingItem();
        }

//        // === 强制锁定旋转 ===
//        FrozenRotation frozen = FROZEN_ROTATIONS.get(livingEntity);
//        if (frozen != null) {
//            // 强制将实体的旋转设置为记录的值
//            livingEntity.setYRot(frozen.yaw);
//            livingEntity.setXRot(frozen.pitch);
//            livingEntity.yHeadRot = frozen.yaw; // 也锁定头部旋转
//            livingEntity.yBodyRot = frozen.yaw; // 也锁定身体旋转
//        } else {
//            // 如果Map中没有记录（理论上不该发生），则使用当前值锁定
//            livingEntity.setYRot(livingEntity.yRotO);
//            livingEntity.setXRot(livingEntity.xRotO);
//        }

        // 取消攻击和使用物品
        if (livingEntity instanceof Player player) {
            player.swingTime = 0;  // 重置攻击冷却
            player.stopUsingItem();  // 停止使用物品

            //player.setXRot(0);
            //player.setYRot(0);  // 锁定旋转

            player.setPos(player.getX(),player.getY(),player.getZ());  // 锁定位置
        }

        //// 记录初始位置（效果开始时）
        //if (!FROZEN_DATA.containsKey(livingEntity)) {
        //    FROZEN_DATA.put(livingEntity, new FrozenData(livingEntity));
        //}
//
        //FrozenData data = FROZEN_DATA.get(livingEntity);
        //if (data != null) {
        //    // 强制设置位置（服务器端执行）
        //    if (!livingEntity.level().isClientSide()) {
        //        livingEntity.setPos(data.x, data.y, data.z);
        //        // 同时设置上一刻的位置，减少插值抖动
        //        livingEntity.xo = data.x;
        //        livingEntity.yo = data.y;
        //        livingEntity.zo = data.z;
        //    }
//
        //    // 强制停止所有运动（最关键！）
        //    livingEntity.setDeltaMovement(Vec3.ZERO);
        //}


        // === 核心：设置彩色发光 ===
        // 确保只在服务端执行，避免重复操作和同步问题
        if (!livingEntity.level().isClientSide()) {
            // 1. 获取世界的主计分板
            Scoreboard scoreboard = livingEntity.level().getScoreboard();
            // 2. 为你的效果创建一个唯一的队伍名称（避免与其他模组冲突）
            String teamName = "eid_timestop_glow"; // 例如用你的modid做前缀

            // 3. 获取或创建队伍
            PlayerTeam glowTeam = scoreboard.getPlayerTeam(teamName);
            if (glowTeam == null) {
                glowTeam = scoreboard.addPlayerTeam(teamName);
                // 4. 设置队伍颜色，例如：AQUA（青色）
                glowTeam.setColor(ChatFormatting.AQUA);
            }

            // 5. 将实体加入队伍
            scoreboard.addPlayerToTeam(livingEntity.getScoreboardName(), glowTeam);

            // 6. 启用发光效果
            livingEntity.setGlowingTag(true);

        }

        // 如果没有水平碰撞，调用父类的默认处理逻辑
        return super.applyEffectTick(livingEntity, amplifier);
    }

    // 判断是否在当前游戏刻应用效果
    // @param duration 效果剩余持续时间（刻）
    // @param amplifier 效果强度等级
    // @return boolean 是否在此刻应用效果
    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        // 始终返回true，表示每游戏刻都要调用applyEffectTick
        return true;
    }

//    // 内部类，用于存储旋转值
//    private static class FrozenRotation {
//        public final float yaw;
//        public final float pitch;
//        FrozenRotation(float yaw, float pitch) {
//            this.yaw = yaw;
//            this.pitch = pitch;
//        }
//    }

}