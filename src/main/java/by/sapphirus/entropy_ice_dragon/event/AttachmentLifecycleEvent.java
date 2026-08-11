package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyReverseScaleService;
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
      EntropyReverseScaleService.reconcileAvailablePlayer(serverPlayer);
    }

    // Remove stale values written by older versions before these attachments became transient.
    player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_ENTROPY_ICE_AMPLIFIER);
    if (!player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
      player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_DAMAGE);
    }
    player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_ONHURT);

    if (!player.hasEffect(EIDEffects.TIMELINE_EFFECT)) {
      player.removeData(EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER);
    }

    if (!player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)) {
      player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK);
      player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT);
    }

    player.removeData(EIDAttachments.ENTROPY_ORDER_MISSILE_AMPLIFIER);
    player.removeData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL);
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      EntropyReverseScaleService.reconcileAvailablePlayer(player);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerClone(PlayerEvent.Clone event) {
    if (!(event.getEntity() instanceof ServerPlayer clone)
        || !(event.getOriginal() instanceof ServerPlayer original)) {
      return;
    }
    if (event.isWasDeath()) {
      EntropyReverseScaleService.clearDeathClone(original, clone);
    } else {
      // NeoForge copies all serializable attachments for non-death clones before LOWEST handlers.
      EntropyReverseScaleService.reconcileAvailablePlayer(clone);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerDeath(LivingDeathEvent event) {
    if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
      EntropyReverseScaleService.onPlayerDeath(player);
    }
  }

  @SubscribeEvent
  public static void onPlayerPostTick(PlayerTickEvent.Post event) {
    if (event.getEntity() instanceof ServerPlayer player
        && EntropyReverseScaleService.hasPendingRestore(player)) {
      EntropyReverseScaleService.processPendingRestore(player);
    }
  }
}
