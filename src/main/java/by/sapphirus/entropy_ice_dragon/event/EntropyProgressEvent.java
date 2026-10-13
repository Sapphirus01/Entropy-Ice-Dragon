package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIcePowerEffect;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Lifecycle for the persisted low-entropy progress and fire-resistance grace. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyProgressEvent {
  private EntropyProgressEvent() {}

  @SubscribeEvent
  public static void onPlayerPostTick(PlayerTickEvent.Post event) {
    Player player = event.getEntity();
    if (player.level().isClientSide) {
      return;
    }
    if (!player.isAlive()
        || PlayerUtil.playerIsNotEntropyIceDragon(player)
        || !player.hasEffect(EIDEffects.ENTROPY_ICE_POWER_EFFECT)) {
      EntropyIcePowerEffect.clearProgress(player);
    }
    LowEntropyResistanceEvent.tickGrace(player);
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerClone(PlayerEvent.Clone event) {
    Player clone = event.getEntity();
    Player original = event.getOriginal();
    if (clone.level().isClientSide) {
      return;
    }
    if (event.isWasDeath()) {
      clear(original);
      clear(clone);
    } else {
      EntropyIcePowerEffect.copyProgress(original, clone);
      LowEntropyResistanceEvent.copyGrace(original, clone);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerDeath(LivingDeathEvent event) {
    if (!event.isCanceled()
        && !event.getEntity().level().isClientSide
        && event.getEntity() instanceof Player player) {
      clear(player);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onEffectRemoved(MobEffectEvent.Remove event) {
    if (event.isCanceled()
        || event.getEntity().level().isClientSide
        || !(event.getEntity() instanceof Player player)) {
      return;
    }
    if (event.getEffect().is(EIDEffects.ENTROPY_ICE_POWER_EFFECT.getKey())) {
      EntropyIcePowerEffect.clearProgress(player);
    } else if (event.getEffect().is(EIDEffects.LOW_ENTROPY_RESISTANCE_EFFECT.getKey())) {
      LowEntropyResistanceEvent.clearGrace(player);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onEffectExpired(MobEffectEvent.Expired event) {
    MobEffectInstance effect = event.getEffectInstance();
    if (event.isCanceled()
        || event.getEntity().level().isClientSide
        || !(event.getEntity() instanceof Player player)
        || effect == null) {
      return;
    }
    if (effect.is(EIDEffects.ENTROPY_ICE_POWER_EFFECT)) {
      EntropyIcePowerEffect.clearProgress(player);
    } else if (effect.is(EIDEffects.LOW_ENTROPY_RESISTANCE_EFFECT)) {
      LowEntropyResistanceEvent.clearGrace(player);
    }
  }

  private static void clear(Player player) {
    EntropyIcePowerEffect.clearProgress(player);
    LowEntropyResistanceEvent.clearGrace(player);
  }
}
