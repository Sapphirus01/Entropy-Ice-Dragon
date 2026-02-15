package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class DietEvent {
    @SubscribeEvent
    public static void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof Player player) {
            if (Entropy_ice_dragon.isEntropyIceDragon(player)){
                // 获取被使用的物品.获取物品id
                String ItemID = BuiltInRegistries.ITEM.getKey(event.getItem().getItem()).toString();
                // 吃冰和雪
                if (ItemID.equals("minecraft:ice")) {
                    EntropyAttachmentHandler.addEntropy(player, -1);
                }
                if (ItemID.equals("minecraft:packed_ice")) {
                    EntropyAttachmentHandler.addEntropy(player, -2);
                }
                if (ItemID.equals("minecraft:blue_ice")) {
                    EntropyAttachmentHandler.addEntropy(player, -4);
                }
                if (ItemID.equals("minecraft:snow")) {
                    EntropyAttachmentHandler.addEntropy(player, -1);
                }
                if (ItemID.equals("minecraft:snow_block")) {
                    EntropyAttachmentHandler.addEntropy(player, -2);
                }
            }
        }
    }
}
