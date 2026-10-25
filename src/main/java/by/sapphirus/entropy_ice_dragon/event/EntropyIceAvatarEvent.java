package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAvatarService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/** Routes damage and every control-effect removal path through one avatar state machine. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyIceAvatarEvent {
  private EntropyIceAvatarEvent() {}

  /** Runs after entropy ice tenacity and all other earlier damage modifiers. */
  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onDamage(LivingDamageEvent.Pre event) {
    if (event.getEntity() instanceof ServerPlayer player
        && EntropyIceAvatarService.absorbDamage(player, event.getNewDamage(), event.getSource())) {
      event.setNewDamage(0.0F);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onRemoved(MobEffectEvent.Remove event) {
    if (event.getEntity() instanceof ServerPlayer player
        && event.getEffect().is(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT.getKey())) {
      EntropyIceAvatarService.onRemovalScheduled(player, event.getEffectInstance());
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onExpired(MobEffectEvent.Expired event) {
    MobEffectInstance effect = event.getEffectInstance();
    if (event.getEntity() instanceof ServerPlayer player
        && effect != null
        && effect.is(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
      EntropyIceAvatarService.onRemovalScheduled(player, effect);
    }
  }
}
