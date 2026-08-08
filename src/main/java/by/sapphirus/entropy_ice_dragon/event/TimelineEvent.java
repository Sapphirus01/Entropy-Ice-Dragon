package by.sapphirus.entropy_ice_dragon.event;

import static by.sapphirus.entropy_ice_dragon.utils.EntityUtil.getPlayerFromLivingEntity;
import static by.sapphirus.entropy_ice_dragon.utils.EntityUtil.livingEntityIsNotPlayer;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class TimelineEvent {
  @SubscribeEvent
  public static void damageDismiss(LivingIncomingDamageEvent event) {
    if (event.getEntity().level().isClientSide
        || livingEntityIsNotPlayer(event.getEntity())
        || !event.getEntity().hasEffect(EIDEffects.TIMELINE_EFFECT)) {
      return;
    }
    Player player = getPlayerFromLivingEntity(event.getEntity());
    // 获取时间线条数，并生成随机数，来决定此次攻击是否命中,若干时间线中只有一条玩家会被命中
    int stacks = player.getData(EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER);
    int timelines = stacks / 3 + 1;
    int hitNumber = ThreadLocalRandom.current().nextInt(timelines); // 这个方法会生成一个0~(timelines-1)的随机整数
    if (hitNumber != 0) {
      event.setCanceled(true);
    }
  }
}
