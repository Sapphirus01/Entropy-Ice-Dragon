package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyChangeEvent {
    // PlayerTickEvent是一个抽象类，不能直接监听，需要监听它的子类
    //@SubscribeEvent
    //public static void onPlayerTick(PlayerTickEvent.Post event) {
    //    Player player = event.getEntity();
    //    // 属性实例.getValue()可以获取属性值
    //    //double entropy = player.getAttribute(EIDAttributes.ENTROPY).getValue();
    //    //DragonUtils.isSpecies(player, ResourceKey.create())
//
    //    // 自然熵变
    //    Holder<Biome> biomeHolder = player.level().getBiome(player.blockPosition()); // 通过方块网格位置获取玩家群系存入群系持有器中
    //    ResourceKey<Biome> biomeResourceKey = biomeHolder.unwrapKey().orElse(null); // unwrapKey()返回一个可能为空的资源键，orElse(资源键0)当返回为空时，用资源键0代替
//
    //}

    // 判断实体有没有“熵变”效果
    public boolean haveEffect(LivingEntity livingEntity) {
        if (livingEntity != null && livingEntity.hasEffect(EIDEffects.ENTROPYCHANGE_EFFECT)) {
            return true;
        }
        else
            return false;
    }


}
