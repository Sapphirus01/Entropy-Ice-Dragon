package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class AttachmentLifecycleEvent {
  private AttachmentLifecycleEvent() {}

  @SubscribeEvent
  public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
    Player player = event.getEntity();
    if (player.level().isClientSide) {
      return;
    }

    if (!player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)) {
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_HEALTH);
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_ABSORPTION);
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_FOODLEVEL);
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_SATURATION);
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_ENTROPY);
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_MOBEFFECTINSTANCES);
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

    player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK);
    if (!player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)) {
      player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT);
    }

    player.removeData(EIDAttachments.ENTROPY_ORDER_MISSILE_AMPLIFIER);
    player.removeData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL);
  }
}
