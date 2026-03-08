package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

// TimeStop类 - 自定义的"时停"状态效果
// 继承自Minecraft的状态效果基类
@Slf4j
public class TimeSlowEffect extends MobEffect {
  private static final String TIME_SLOW_MODIFIER_ID = "time_slow";

  public TimeSlowEffect(MobEffectCategory category, int color) {
    super(category, color);
    // 移动速度
    this.addAttributeModifier(
        Attributes.MOVEMENT_SPEED,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_SLOW_MODIFIER_ID),
        -0.15,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 跳跃强度
    this.addAttributeModifier(
        Attributes.JUMP_STRENGTH,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_SLOW_MODIFIER_ID),
        -0.15,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 攻击速度
    this.addAttributeModifier(
        Attributes.ATTACK_SPEED,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_SLOW_MODIFIER_ID),
        -0.15,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 破坏方块速度
    this.addAttributeModifier(
        Attributes.BLOCK_BREAK_SPEED,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_SLOW_MODIFIER_ID),
        -0.15,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 潜行速度
    this.addAttributeModifier(
        Attributes.SNEAKING_SPEED,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_SLOW_MODIFIER_ID),
        -0.15,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    // 水下挖掘速度
    this.addAttributeModifier(
        Attributes.SUBMERGED_MINING_SPEED,
        ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, TIME_SLOW_MODIFIER_ID),
        -0.15,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
    // 处理非玩家实体
    if (entity instanceof Mob mob) {
      affectMob(mob);
    }

    // 处理玩家（其他实体可能没有这些属性）
    if (entity instanceof Player player) {
      affectPlayer(player, amplifier);
    }

    return true;
  }

  // TODO: 在需求明确后实现对非玩家实体的影响，目前先占位
  private void affectMob(Mob mob) {}

  private void affectPlayer(Player player, int amplifier) {
    try (var level = player.level()) {
      if (level.isClientSide()) {
        return;
      }

      // 攻击速度减慢 (每级减慢15%)
      slowDownAffect(player, amplifier);
      // 物品使用速度减慢 (每级增加15%使用时间)
      if (player.isUsingItem()) {
        slowDownUsingItem(player, amplifier);
      }
    } catch (Exception e) {
      log.error("Error retrieving biome from level, won't apply the effect.", e);
    }
  }

  private void slowDownAffect(Player player, int amplifier) {
    // 获取当前攻击冷却值（0-20，20表示可以攻击）
    // 计算减速比例：每级减慢15%恢复速度
    float recoveryMultiplier = 1.0f - (0.15f * (amplifier + 1));
    // 减慢攻击冷却恢复
    player.attackAnim = Math.max(20, player.attackAnim + recoveryMultiplier);
  }

  private void slowDownUsingItem(Player player, int amplifier) {
    int remainingTicks = player.getUseItemRemainingTicks();

    if (remainingTicks > 0) {
      // 每级增加15%使用时间
      float timeMultiplier = 1.0f + (0.15f * (amplifier + 1));

      // 计算需要跳过的刻数
      int skipTicks = (int) Math.floor(timeMultiplier);

      // 每skipTicks刻才减少1刻使用时间
      if (player.tickCount % Math.max(1, skipTicks) == 0) {
        player.setRemainingFireTicks(remainingTicks - 1);
      }
    }
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }
}
