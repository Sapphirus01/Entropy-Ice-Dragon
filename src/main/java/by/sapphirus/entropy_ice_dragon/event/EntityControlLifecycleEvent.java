package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntityControlStateService;
import by.sapphirus.entropy_ice_dragon.service.ExileService;
import by.sapphirus.entropy_ice_dragon.service.TimeStopService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Local lifecycle reconciliation for persistent exile and time-stop control leases. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntityControlLifecycleEvent {
  private EntityControlLifecycleEvent() {}

  @SubscribeEvent
  public static void onEntityJoin(EntityJoinLevelEvent event) {
    reconcileAndSync(event.getEntity());
  }

  @SubscribeEvent
  public static void onEntityTick(EntityTickEvent.Post event) {
    if (event.getEntity() instanceof LivingEntity livingEntity) {
      ExileService.reconcileDimensions(livingEntity);
    }
    reconcile(event.getEntity());
  }

  @SubscribeEvent
  public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
    reconcileAndSync(event.getEntity());
  }

  @SubscribeEvent
  public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
    reconcileAndSync(event.getEntity());
  }

  @SubscribeEvent
  public static void onPlayerClone(PlayerEvent.Clone event) {
    // Death does not copy effects. End-return clones do copy effects, but vanilla only copies the
    // PlayerPersisted subsection of NeoForge data, so retain the exact service baselines here.
    if (!event.isWasDeath()) {
      EntityControlStateService.copyForNonDeathClone(event.getOriginal(), event.getEntity());
      TimeStopService.copyForNonDeathClone(event.getOriginal(), event.getEntity());
    }
    reconcileAndSync(event.getEntity());
  }

  @SubscribeEvent
  public static void onStartTracking(PlayerEvent.StartTracking event) {
    if (event.getEntity() instanceof ServerPlayer observer) {
      ExileService.syncToObserver(observer, event.getTarget());
    }
  }

  private static void reconcile(Entity entity) {
    if (entity instanceof LivingEntity livingEntity && !livingEntity.level().isClientSide) {
      ExileService.reconcile(livingEntity);
      TimeStopService.reconcile(livingEntity);
    }
  }

  private static void reconcileAndSync(Entity entity) {
    if (entity instanceof LivingEntity livingEntity && !livingEntity.level().isClientSide) {
      ExileService.reconcileAndSync(livingEntity);
      TimeStopService.reconcile(livingEntity);
    }
  }
}
