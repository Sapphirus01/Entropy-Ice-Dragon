package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attribute.EIDAttributes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyChangeEvent {
    // PlayerTickEvent是一个抽象类，不能直接监听，需要监听它的子类
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        // 属性实例.getValue()可以获取属性值
        //double entropy = player.getAttribute(EIDAttributes.ENTROPY).getValue();
        //DragonUtils.isSpecies(player, ResourceKey.create())

        // 自然熵变
        Holder<Biome> biomeHolder = player.level().getBiome(player.blockPosition()); // 通过方块网格位置获取玩家群系存入群系持有器中
        ResourceKey<Biome> biomeResourceKey = biomeHolder.unwrapKey().orElse(null); // unwrapKey()返回一个可能为空的资源键，orElse(资源键0)当返回为空时，用资源键0代替

        AttributeInstance entropy = player.getAttribute(EIDAttributes.ENTROPY);
        if (entropy != null) {
            // 使用builder添加自定义属性
            AttributeSupplier.Builder builder = AttributeSupplier.builder();
            builder.add(entropy.getAttribute()); // 这里添加的是属性持有器
            // 获取玩家的属性映射并合并新属性
            AttributeMap attributeMap = (AttributeMap) player.getAttributes();
        }
    }

    // 判断实体有没有“熵变”效果
    public boolean haveEffect(LivingEntity livingEntity) {
        if (livingEntity != null && livingEntity.hasEffect(EIDEffects.ENTROPYCHANGE_EFFECT)) {
            return true;
        }
        else
            return false;
    }

    // 玩家重生时熵值归零
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            Player player = event.getEntity();
            AttributeInstance entropy = player.getAttribute(EIDAttributes.ENTROPY);
            if (entropy != null) {
                entropy.setBaseValue(0);
            }
        }
    }


}
