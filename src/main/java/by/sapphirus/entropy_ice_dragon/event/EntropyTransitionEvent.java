package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.service.EntropyCoreService;
import by.sapphirus.entropy_ice_dragon.service.EntropyTransitionService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyTransitionEvent {
  private EntropyTransitionEvent() {}

  @SubscribeEvent
  public static void onTick(PlayerTickEvent.Post event) {
    EntropyTransitionService.tick(event.getEntity());
  }

  @SubscribeEvent(priority = EventPriority.LOW)
  public static void onDamage(LivingIncomingDamageEvent event) {
    if (event.getEntity().level().isClientSide
        || !(event.getEntity() instanceof Player player)
        || PlayerUtil.playerIsNotEntropyIceDragon(player)
        || EntropyCoreService.isApplyingDamage(player)
        || event.getSource().is(EIDDamageTypes.ENTROPY_ICE_AVATAR)
        || EIDDamageTypes.isCondensationChaosIcicle(event.getSource())) {
      return;
    }
    event.setAmount(
        (float) (event.getAmount() * EntropyTransitionService.defensiveMultiplier(player)));
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onDeath(LivingDeathEvent event) {
    if (!event.isCanceled()
        && !event.getEntity().level().isClientSide
        && event.getEntity() instanceof Player player) {
      EntropyTransitionService.clear(player);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onClone(PlayerEvent.Clone event) {
    if (event.getEntity().level().isClientSide) {
      return;
    }
    if (event.isWasDeath()) {
      EntropyTransitionService.clear(event.getEntity());
    } else {
      EntropyTransitionService.copy(event.getOriginal(), event.getEntity());
    }
  }
}
