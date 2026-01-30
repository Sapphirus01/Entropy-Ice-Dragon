package by.sapphirus.entropy_ice_dragon.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class EntropyIceScaleEffect extends MobEffect {

    public static float health;
    public static float absorption;

    public static int foodLevel;
    public static float saturation;


    public EntropyIceScaleEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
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
    public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier){
        health = livingEntity.getHealth();
        absorption = livingEntity.getAbsorptionAmount();

        if (livingEntity instanceof Player player){
            foodLevel = player.getFoodData().getFoodLevel();
            saturation = player.getFoodData().getSaturationLevel();
        }
    }
}
