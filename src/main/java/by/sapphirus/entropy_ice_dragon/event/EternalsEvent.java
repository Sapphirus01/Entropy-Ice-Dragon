package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.Objects;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EternalsEvent {

    @SubscribeEvent
    public static void milkSapphirus(LivingDamageEvent.Pre event) {
        LivingEntity attacked = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        if (attacked instanceof Player player1 && attacker instanceof Player player2) {
            // 用“==”比较字符串，比较的是引用（地址），由于这是两个不同的实例，所以一定会返回false
            // 用“equals”比较字符串，比较的是内容（值），会返回true
            if (Objects.equals((String) player1.getGameProfile().getName(), "_sapphirus_") && (String)player2.getGameProfile().getName()=="Eternals_") {
                if (player2.getMainHandItem().getItem() == Items.BUCKET) {
                    player2.sendSystemMessage(Component.literal("噫噫，那里不可以"));
                    player2.getMainHandItem().shrink(1);
                    // player2.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.MILK_BUCKET, 1));
                    player2.addItem(new ItemStack(Items.MILK_BUCKET,1));
                    // player2.addEffect(new MobEffectInstance(MobEffects.POISON,10,1));
                    // player2.removeEffect(MobEffects.POISON);
                }
            }
        }
    }
}
