package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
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
        // 一些自定义属性
        AttributeInstance entropy = livingEntity.getAttribute(EIDAttributes.ENTROPY);
        double entropy_ice_core = livingEntity.getAttribute(EIDAttributes.ENTROPYICECORE).getValue();
        double entropy_to_order = livingEntity.getAttribute(EIDAttributes.ENTROPYTOORDER).getValue();

        if (livingEntity instanceof Player player) {
            // 缺陷 熵核凝冰
            if (EntropyAttachmentHandler.getEntropy(player) > entropy_ice_core) {
                livingEntity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false, false));
                livingEntity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 0, false, false, false));
                livingEntity.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 0, false, false, false));
            }
            // 熵冰归序
            if (EntropyAttachmentHandler.getEntropy(player) < 6 && entropy_to_order > 0) {
                livingEntity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, (int) entropy_to_order - 1, false, false, false));
                livingEntity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, (int) entropy_to_order - 1, false, false, false));
            }

            // 熵变
            if (isHotBiome(biome)) {
                HotBiomeEntropy(player,entropy_to_order);
            }
            else if (isColdBiome(biome)) {
                ColdBiomeEntropy(player);
            }
        }

        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 40 == 0;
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
    public void HotBiomeEntropy(Player player, double entropy_to_order) {
        double amount = 0.2-0.04*entropy_to_order;
        EntropyAttachmentHandler.addEntropy(player, amount);
    }

    // 寒带群系熵减
    public void ColdBiomeEntropy(Player player) {
        double amount = -0.2;
        EntropyAttachmentHandler.addEntropy(player, amount);
    }
}
