package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

// TimeStop类 - 自定义的"时停"状态效果
// 继承自Minecraft的状态效果基类
public class TimeStopEffect extends MobEffect {
  private static final String TIME_STOP_MODIFIER_ID = "time_stop";

  /**
   * @param category 效果分类（正面/负面/中性）
   * @param color 效果粒子和GUI显示的颜色（十六进制RGB）
   */
  public TimeStopEffect(MobEffectCategory category, int color) {
    super(category, color);
    // 移动速度
    this.addAttributeModifier(
        Attributes.MOVEMENT_SPEED,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_STOP_MODIFIER_ID),
        -10f,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 攻击速度
    this.addAttributeModifier(
        Attributes.SNEAKING_SPEED,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_STOP_MODIFIER_ID),
        -10f,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 攻击伤害
    this.addAttributeModifier(
        Attributes.ATTACK_DAMAGE,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_STOP_MODIFIER_ID),
        -1f,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 跳跃强度
    this.addAttributeModifier(
        Attributes.JUMP_STRENGTH,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_STOP_MODIFIER_ID),
        -1f,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 重力
    this.addAttributeModifier(
        Attributes.GRAVITY,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_STOP_MODIFIER_ID),
        -1f,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
  }

  /**
   * 每刻应用效果的方法 在拥有该效果的实体上每游戏刻调用一次
   *
   * @param livingEntity 受效果影响的实体
   * @param amplifier 效果强度等级（0为基础等级）
   * @return boolean 表示效果是否成功应用
   */
  @Override
  public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
    // 阻止跳跃
    livingEntity.setJumping(false);

    // 设置无重力
    // livingEntity.setNoGravity(false);
    // 立即停止所有垂直运动
    Vec3 motion = livingEntity.getDeltaMovement();
    livingEntity.setDeltaMovement(Vec3.ZERO);

    // === 停止AI ===
    if (livingEntity instanceof Mob mob) {

      mob.setXRot(livingEntity.xRotO);
      mob.setYRot(livingEntity.yRotO);
      // 1. 禁用AI（停止自主移动、攻击等）
      mob.setNoAi(true);

      // 2. 强制停止当前所有动作
      mob.setAggressive(false); // 停止攻击状态
      mob.setTarget(null); // 清除攻击目标

      // 3. 对于可驯服动物，防止被驯服
      if (mob instanceof TamableAnimal tamable) {
        tamable.setOrderedToSit(false); // 防止坐下状态
      }

      // 4. 停止使用物品（如果有）
      mob.stopUsingItem();
    }

    // 取消攻击和使用物品
    if (livingEntity instanceof Player player) {
      player.swingTime = 0; // 重置攻击冷却
      player.stopUsingItem(); // 停止使用物品

      // player.setXRot(0);
      // player.setYRot(0);  // 锁定旋转

      player.setPos(player.getX(), player.getY(), player.getZ()); // 锁定位置
    }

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

    @Override
    public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
        Collection<MobEffectInstance> effectInstances = livingEntity.getActiveEffects();
        List<MobEffectInstance> newEffectInstances = new ArrayList<>();
        for (MobEffectInstance effectInstance : effectInstances) {
            if (effectInstance.getEffect() == EIDEffects.TIME_STOP_EFFECT) {
                continue;
            }
            MobEffectInstance newEffectInstance = new MobEffectInstance(effectInstance.getEffect());
            newEffectInstances.add(newEffectInstance);
            livingEntity.removeEffect(effectInstance.getEffect());
        }
        for (MobEffectInstance effectInstance : newEffectInstances) {
            MobEffectInstance newEffectInstance = new MobEffectInstance(effectInstance.getEffect(), (int) (effectInstance.getDuration() * (1 - (amplifier + 1) * 0.2)), effectInstance.getAmplifier() - 1);
            livingEntity.addEffect(newEffectInstance);
        }
    }

    // “时停”效果结束
  public static void onEffectExpired(LivingEntity livingEntity, int amplifier) {
    livingEntity.setNoGravity(false);
    if (livingEntity instanceof Mob mob) {
      mob.setNoAi(false);
    }
    // 用的是实体.setGlowingTag()，ai给的方法有误
    livingEntity.setGlowingTag(false);
  }
}
