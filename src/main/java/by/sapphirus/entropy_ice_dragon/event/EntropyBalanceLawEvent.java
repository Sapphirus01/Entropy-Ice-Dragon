package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyBalanceLawEvent {
  private static final double LOW_ENTROPY_THRESHOLD = 7.0;
  private static final double HIGH_ENTROPY_THRESHOLD = 15.0;

  @SubscribeEvent(priority = EventPriority.NORMAL)
  public static void onDamage(LivingDamageEvent.Pre event) {
    if (event.getEntity().level().isClientSide
        || !(event.getEntity() instanceof Player player)
        || !PlayerUtil.playerIsEntropyIceDragon(player)) {
      return;
    }
    var damageTypeKey = event.getSource().typeHolder().unwrapKey();
    if ((damageTypeKey.isPresent()
            && damageTypeKey.get().equals(EIDDamageTypes.ENTROPY_ICE_AVATAR))
        || EIDDamageTypes.isCondensationChaosIcicle(event.getSource())) {
      return;
    }

    float currentDamage = event.getNewDamage();
    if (!(currentDamage > 0.0F)) {
      return;
    }

    double entropy = EntropyAttachmentHandler.getEntropy(player);
    if (entropy < LOW_ENTROPY_THRESHOLD) {
      event.setNewDamage(currentDamage * 0.5F);
    } else if (entropy > HIGH_ENTROPY_THRESHOLD) {
      event.setNewDamage(currentDamage * 1.5F);
    }
  }
}
