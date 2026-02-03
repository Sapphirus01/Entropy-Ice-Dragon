package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attribute.EIDAttributes;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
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

        if (biome.equals(ResourceLocation.parse("minecraft:desert"))) {
            AttributeInstance entropy = livingEntity.getAttribute(EIDAttributes.ENTROPY);
            AttributeModifier attributeModifier = new AttributeModifier(ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID,"entropy"),0.005,
                    AttributeModifier.Operation.ADD_VALUE);
            entropy.addPermanentModifier(attributeModifier);
        }
        if (biome.equals(ResourceLocation.parse("minecraft:badlands"))) {
            AttributeInstance entropy = livingEntity.getAttribute(EIDAttributes.ENTROPY);
            AttributeModifier attributeModifier = new AttributeModifier(ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID,"entropy"),0.005,
                    AttributeModifier.Operation.ADD_VALUE);
            entropy.addPermanentModifier(attributeModifier);
        }
        if (biome.equals(ResourceLocation.parse("minecraft:savanna"))) {
            AttributeInstance entropy = livingEntity.getAttribute(EIDAttributes.ENTROPY);
            AttributeModifier attributeModifier = new AttributeModifier(ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID,"entropy"),0.005,
                    AttributeModifier.Operation.ADD_VALUE);
            entropy.addPermanentModifier(attributeModifier);
        }

        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
