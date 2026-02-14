package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class EntropyIceScaleEffect extends MobEffect {

    public static float health;
    public static float absorption;

    public static int foodLevel;
    public static float saturation;

    public static double entropy;

    public static Collection<MobEffectInstance> effectInstances;
    public static List<MobEffectInstance> effectInstanceList = new ArrayList<>();


    public EntropyIceScaleEffect(MobEffectCategory category, int color) {
        super(category, color);
            // 盔甲值
            this.addAttributeModifier(Attributes.ARMOR,
                    ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "entropy_ice_scale"), 4,
                    AttributeModifier.Operation.ADD_VALUE 
            );
            // 盔甲韧性
            this.addAttributeModifier(Attributes.ARMOR_TOUGHNESS,
                    ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "entropy_ice_scale"), 2,
                    AttributeModifier.Operation.ADD_VALUE 
            );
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

            entropy = EntropyAttachmentHandler.getEntropy(player);
        }
        // 药水效果列表
        effectInstances = livingEntity.getActiveEffects();
        for (MobEffectInstance mobEffectInstance : effectInstances) {
            // getActiveEffects()方法得到的效果实例都是浅拷贝（引用），是动态、实时的，不能用于“回溯”
            // new MobEffectInstance(效果实例)方法得到的效果实例是深拷贝（复制），是静态的，可以用于“回溯”
            MobEffectInstance mobEffectInstance1 = new MobEffectInstance(mobEffectInstance);
            effectInstanceList.add(mobEffectInstance1);
        }
    }

    // “熵冰鳞”效果结束
    public static void onEffectExpired(LivingEntity livingEntity, int amplifier) {
        livingEntity.setHealth(health);
        livingEntity.setAbsorptionAmount(absorption);

        if (livingEntity instanceof Player player) {
            player.getFoodData().setFoodLevel(foodLevel);
            player.getFoodData().setSaturation(saturation);

            EntropyAttachmentHandler.setEntropy(player,entropy);

        }
        // 设置药水效果
        for (MobEffectInstance mobEffectInstance : effectInstanceList) {
            if (!(mobEffectInstance.getEffect().value() instanceof EntropyIceScaleEffect)) {
                livingEntity.addEffect(mobEffectInstance);
            }
        }

        effectInstanceList.clear();
    }
}
