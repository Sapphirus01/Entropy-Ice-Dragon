package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.TimeStopService;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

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
        Entropy_ice_dragon.addonId(TIME_STOP_MODIFIER_ID),
        -0.15f,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 潜行速度
    this.addAttributeModifier(
        Attributes.SNEAKING_SPEED,
        Entropy_ice_dragon.addonId(TIME_STOP_MODIFIER_ID),
        -0.15f,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 攻击速度
    this.addAttributeModifier(
        Attributes.ATTACK_SPEED,
        Entropy_ice_dragon.addonId(TIME_STOP_MODIFIER_ID),
        -0.15f,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 跳跃强度
    this.addAttributeModifier(
        Attributes.JUMP_STRENGTH,
        Entropy_ice_dragon.addonId(TIME_STOP_MODIFIER_ID),
        -0.15f,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 重力
    this.addAttributeModifier(
        Attributes.GRAVITY,
        Entropy_ice_dragon.addonId(TIME_STOP_MODIFIER_ID),
        -0.15f,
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
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    if (livingEntity.level().isClientSide) {
      return true;
    }

    TimeStopService.ensureManaged(livingEntity);
    if (livingEntity instanceof Mob mob) {
      mob.setJumping(false);
      mob.setNoAi(true);
      mob.setNoGravity(true);
      mob.setDeltaMovement(Vec3.ZERO);
    }
    return true;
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
    TimeStopService.ensureManaged(livingEntity);
  }

  @Override
  public void onMobRemoved(
      @NotNull LivingEntity livingEntity,
      int amplifier,
      @NotNull Entity.RemovalReason removalReason) {
    TimeStopService.cleanup(livingEntity);
  }

  // “时停”效果结束
  public static void onEffectRemoveOrExpired(LivingEntity livingEntity) {
    TimeStopService.cleanup(livingEntity);
  }
}
