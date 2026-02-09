package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.WeakHashMap;

// TimeStop类 - 自定义的"时停"状态效果
// 继承自Minecraft的状态效果基类
public class TimeSlowEffect extends MobEffect {
    // 存储原始攻击冷却值
    private static final WeakHashMap<LivingEntity, Float> originalAttackTicks = new WeakHashMap<>();

    public TimeSlowEffect(MobEffectCategory category, int color) {
        super(category, color);
            // 移动速度
            this.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"), -0.15,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            );
            // 跳跃强度
            this.addAttributeModifier(Attributes.JUMP_STRENGTH,
                    ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"), -0.15,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            );
            // 攻击速度
            this.addAttributeModifier(Attributes.ATTACK_SPEED,
                    ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"), -0.15,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            );
            // 破坏方块速度
            this.addAttributeModifier(Attributes.BLOCK_BREAK_SPEED,
                    ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"), -0.15,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            );
            // 潜行速度
            this.addAttributeModifier(Attributes.SNEAKING_SPEED,
                    ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"), -0.15,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            );
            // 水下挖掘速度
            this.addAttributeModifier(Attributes.SUBMERGED_MINING_SPEED,
                    ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"), -0.15,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            );
    }

//    @Override
//    public void onEffectStarted(LivingEntity entity, int amplifier, @Nullable MobEffectInstance oldInstance) {
//        super.onEffectStarted(entity, amplifier);
//
//        // 记录玩家的原始攻击冷却值
//        if (entity instanceof Player player) {
//            // 20是满攻击冷却值
//            originalAttackTicks.put(entity, (float)player.attackStrengthTicker);
//        }
//    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        // 处理非玩家实体
        if (entity instanceof Mob mob) {
            AttributeInstance attack_speed = mob.getAttribute(Attributes.ATTACK_SPEED);
            if (attack_speed == null) {
            }
        }
        // 处理玩家（其他实体可能没有这些属性）
        if (entity instanceof Player player && !entity.level().isClientSide()) {

            // === 1. 攻击速度减慢（每级减慢15%）===
            // 获取当前攻击冷却值（0-20，20表示可以攻击）
            if (player.attackAnim < 20) {
                // 计算减速比例：每级减慢15%恢复速度
                float recoveryMultiplier = 1.0f - (0.15f * (amplifier + 1));

                // 减慢攻击冷却恢复
                player.attackAnim += recoveryMultiplier;

                // 确保不超过最大值
                if (player.attackAnim > 20) {
                    player.attackAnim = 20;
                }
            }

            // === 2. 物品使用速度减慢（每级增加15%使用时间）===
            if (player.isUsingItem()) {
                int remainingTicks = player.getUseItemRemainingTicks();

                if (remainingTicks > 0) {
                    // 每级增加15%使用时间
                    float timeMultiplier = 1.0f + (0.15f * (amplifier + 1));

                    // 计算需要跳过的刻数
                    int skipTicks = (int) Math.floor(timeMultiplier);

                    // 每skipTicks刻才减少1刻使用时间
                    if (entity.tickCount % Math.max(1, skipTicks) == 0) {
                        player.setRemainingFireTicks(remainingTicks - 1);
                    }
                }
            }

        }

        return true;
    }


    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}