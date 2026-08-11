package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class LowEntropyResistanceEvent {
  private static final double ENTROPY_THRESHOLD_PER_LEVEL = 2.0;

  // Exile's HIGHEST isolation must cancel before passive resistance observes the damage.
  @SubscribeEvent(priority = EventPriority.HIGH)
  public static void onIncomingDamage(LivingIncomingDamageEvent event) {
    if (event.getEntity().level().isClientSide
        || !(event.getEntity() instanceof Player player)
        || PlayerUtil.playerIsNotEntropyIceDragon(player)
        || !event.getSource().is(DamageTypeTags.IS_FIRE)) {
      return;
    }

    var resistance = player.getEffect(EIDEffects.LOW_ENTROPY_RESISTANCE_EFFECT);
    if (resistance == null) {
      return;
    }

    long level = Math.max(1L, (long) resistance.getAmplifier() + 1L);
    double threshold = ENTROPY_THRESHOLD_PER_LEVEL * level;
    if (EntropyAttachmentHandler.getEntropy(player) < threshold) {
      event.setCanceled(true);
      player.clearFire();
    }
  }
}
