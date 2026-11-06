package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAvatarService;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStormService;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceTimelineService;
import by.sapphirus.entropy_ice_dragon.service.EntropyReverseScaleService;
import by.sapphirus.entropy_ice_dragon.service.EntropySpeciesCleanupService;
import by.sapphirus.entropy_ice_dragon.service.EntropyVisualStateService;
import by.sapphirus.entropy_ice_dragon.service.LegacyAttachmentSyncService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class AttachmentLifecycleEvent {
  private AttachmentLifecycleEvent() {}

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
    Player player = event.getEntity();
    if (player.level().isClientSide) {
      return;
    }

    if (player instanceof ServerPlayer serverPlayer) {
      if (EntropySpeciesCleanupService.reconcile(serverPlayer)) {
        LegacyAttachmentSyncService.forget(serverPlayer);
        return;
      }
      EntropyReverseScaleService.reconcileAvailablePlayer(serverPlayer);
      EntropyIceAvatarService.reconcileAvailablePlayer(serverPlayer);
      EntropyIceTimelineService.reconcileAvailablePlayer(serverPlayer);
      EntropyIceStormService.reconcileAvailablePlayer(serverPlayer);
    }

    player.removeData(EIDAttachments.ENTROPY_ORDER_MISSILE_AMPLIFIER);
    player.removeData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL);
    if (player instanceof ServerPlayer serverPlayer) {
      LegacyAttachmentSyncService.forget(serverPlayer);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      if (EntropySpeciesCleanupService.reconcile(player)) {
        LegacyAttachmentSyncService.forget(player);
        return;
      }
      EntropyReverseScaleService.reconcileAvailablePlayer(player);
      EntropyIceAvatarService.reconcileAvailablePlayer(player);
      EntropyIceTimelineService.reconcileAvailablePlayer(player);
      EntropyIceStormService.reconcileAvailablePlayer(player);
      LegacyAttachmentSyncService.forget(player);
    }
  }

  @SubscribeEvent
  public static void onPlayerStartTracking(PlayerEvent.StartTracking event) {
    if (event.getEntity() instanceof ServerPlayer observer
        && event.getTarget() instanceof ServerPlayer target) {
      LegacyAttachmentSyncService.syncTo(target, observer);
    }
  }

  @SubscribeEvent
  public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      EntropyIceAvatarService.onPlayerLogout(player);
      EntropyIceTimelineService.onPlayerLogout(player);
      LegacyAttachmentSyncService.forget(player);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerClone(PlayerEvent.Clone event) {
    if (!(event.getEntity() instanceof ServerPlayer clone)
        || !(event.getOriginal() instanceof ServerPlayer original)) {
      return;
    }
    if (EntropySpeciesCleanupService.reconcile(clone)) {
      EntropySpeciesCleanupService.reconcile(original);
      LegacyAttachmentSyncService.forget(original);
      return;
    }
    if (event.isWasDeath()) {
      EntropyReverseScaleService.clearDeathClone(original, clone);
      EntropyIceAvatarService.clearDeathClone(original, clone);
      EntropyIceTimelineService.clearDeathClone(original, clone);
      EntropyIceStormService.clearDeathClone(original, clone);
    } else {
      // NeoForge copies all serializable attachments for non-death clones before LOWEST handlers.
      EntropyReverseScaleService.reconcileAvailablePlayer(clone);
      EntropyIceAvatarService.reconcileAvailablePlayer(clone);
      EntropyIceTimelineService.reconcileAvailablePlayer(clone);
      EntropyIceStormService.reconcileAvailablePlayer(clone);
    }
    LegacyAttachmentSyncService.forget(original);
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerDeath(LivingDeathEvent event) {
    if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
      EntropyReverseScaleService.onPlayerDeath(player);
      EntropyIceAvatarService.onPlayerDeath(player);
      EntropyIceTimelineService.onPlayerDeath(player);
      EntropyIceStormService.clearState(player);
    }
  }

  @SubscribeEvent
  public static void onPlayerPreTick(PlayerTickEvent.Pre event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      // Recover old saves before a stale effect gets an opportunity to tick.
      EntropySpeciesCleanupService.reconcile(player);
    }
  }

  @SubscribeEvent
  public static void onPlayerPostTick(PlayerTickEvent.Post event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      if (EntropySpeciesCleanupService.reconcile(player)) {
        return;
      }
      // A rollback must install its archived avatar before a same-tick removal can settle.
      if (EntropyReverseScaleService.hasPendingRestore(player)) {
        EntropyReverseScaleService.processPendingRestore(player);
      }
      EntropyIceTimelineService.onPlayerPostTick(player);
      EntropyIceAvatarService.onPlayerPostTick(player);
      EntropyIceStormService.tickFinale(player);
      EntropyVisualStateService.reconcile(player);
      LegacyAttachmentSyncService.syncIfChanged(player);
    }
  }
}
