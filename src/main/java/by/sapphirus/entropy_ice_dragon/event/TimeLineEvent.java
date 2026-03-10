package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

import java.util.concurrent.ThreadLocalRandom;

import static by.sapphirus.entropy_ice_dragon.utils.EntityUtil.getPlayerFromLivingEntity;
import static by.sapphirus.entropy_ice_dragon.utils.EntityUtil.livingEntityIsNotPlayer;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class TimeLineEvent {
    @SubscribeEvent
    public static void damageDismiss(LivingIncomingDamageEvent event) {
        if (livingEntityIsNotPlayer(event.getEntity()) || !event.getEntity().hasEffect(EIDEffects.TIMELINE_EFFECT)) {
            return;
        }
        Player player = getPlayerFromLivingEntity(event.getEntity());
        // 获取时间线条数，并生成随机数，来决定此次攻击是否命中,若干时间线中只有一条玩家会被命中
        int timelines = player.getData(EIDAttachments.ENTROPYICE_LEVEL) + 1;
        int hitNumber = ThreadLocalRandom.current().nextInt(timelines);
        if (hitNumber != 0) {
            event.setCanceled(true);
        }
    }
}
