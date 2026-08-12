package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceTimelineService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/** Routes damage and every control-effect removal path through one timeline state machine. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class TimelineEvent {
  private TimelineEvent() {}

  /** Exile HIGHEST and other canceled incoming damage settle before projection selection. */
  @SubscribeEvent(priority = EventPriority.NORMAL)
  public static void onIncomingDamage(LivingIncomingDamageEvent event) {
    if (!event.isCanceled()
        && event.getEntity() instanceof ServerPlayer player
        && EntropyIceTimelineService.shouldCancelIncomingDamage(player, event.getSource())) {
      event.setCanceled(true);
    }
  }

  /** Runs after magic resistance, entropy balance law, and entropy ice tenacity. */
  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onFinalDamage(LivingDamageEvent.Pre event) {
    if (event.getEntity() instanceof ServerPlayer player
        && EntropyIceTimelineService.tryEscapeLethalDamage(
            player, event.getSource(), event.getNewDamage())) {
      event.setNewDamage(0.0F);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onRemoved(MobEffectEvent.Remove event) {
    if (event.getEntity() instanceof ServerPlayer player
        && event.getEffect().is(EIDEffects.TIMELINE_EFFECT.getKey())) {
      EntropyIceTimelineService.onRemovalScheduled(player, event.getEffectInstance());
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onExpired(MobEffectEvent.Expired event) {
    MobEffectInstance effect = event.getEffectInstance();
    if (event.getEntity() instanceof ServerPlayer player
        && effect != null
        && effect.is(EIDEffects.TIMELINE_EFFECT)) {
      EntropyIceTimelineService.onRemovalScheduled(player, effect);
    }
  }
}
