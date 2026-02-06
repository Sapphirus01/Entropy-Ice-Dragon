package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attribute.EIDAttributes;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;

public class EntropyChangeEffect extends MobEffect {
    // 注册
    public EntropyChangeEffect(MobEffectCategory category, int color) {
        super(category,color);
    }

    @Override
    public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {

        Holder<Biome> biomeHolder = livingEntity.level().getBiome(livingEntity.blockPosition());// 通过方块网格位置获取玩家群系存入群系持有器中
        ResourceKey<Biome> biomeResourceKey = biomeHolder.unwrapKey().orElse(null);// unwrapKey()返回一个可能为空的资源键，orElse(资源键0)当返回为空时，用资源键0代替
        ResourceLocation biome = biomeResourceKey.location();

        AttributeInstance entropy = livingEntity.getAttribute(EIDAttributes.ENTROPY);
        // 熵增
        if (isHotBiome(biome)) {
            HotBiomeEntropy(livingEntity,entropy);
        }
        else if (isColdBiome(biome)) {
            ColdBiomeEntropy(livingEntity,entropy);
        }

        if (entropy.getValue() > 13) {
            livingEntity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,2));
            livingEntity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN,2));
            livingEntity.addEffect(new MobEffectInstance(MobEffects.WITHER,2));
        }

        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    // 判断是否为热带群系
    public static boolean isHotBiome(ResourceLocation biome) {
        return biome.equals(ResourceLocation.parse("minecraft:desert")) ||
                biome.equals(ResourceLocation.parse("minecraft:badlands")) ||
                biome.equals(ResourceLocation.parse("minecraft:savanna")) ||
                biome.equals(ResourceLocation.parse("minecraft:jungle")) ||
                biome.equals(ResourceLocation.parse("minecraft:sparse_jungle")) ||
                biome.equals(ResourceLocation.parse("minecraft:bamboo_jungle"));
    }

    // 判断是否为寒带群系
    public static boolean isColdBiome(ResourceLocation biome) {
        return biome.equals(ResourceLocation.parse("minecraft:grove")) ||
                biome.equals(ResourceLocation.parse("minecraft:ice_spikes"));

    }

    // 热带群系熵增
    public void HotBiomeEntropy(LivingEntity livingEntity, AttributeInstance entropy) {
        double value = entropy.getValue();
        value += 0.001;
        entropy.setBaseValue(value);
    }

    // 寒带群系熵减
    public void ColdBiomeEntropy(LivingEntity livingEntity, AttributeInstance entropy) {
        double value = entropy.getValue();
        value -= 0.001;
        entropy.setBaseValue(value);
    }
}
