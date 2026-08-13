package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import by.sapphirus.entropy_ice_dragon.utils.EntityUtil;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIcePowerEvent {
  private static final double HIGH_ENTROPY_THRESHOLD = 15.0;

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onAttack(LivingDamageEvent.Pre event) {
    if (event.getEntity().level().isClientSide) {
      return;
    }
    if (EIDDamageTypes.isCondensationChaosIcicle(event.getSource())) {
      return;
    }

    var entity = event.getSource().getEntity();
    if (EntityUtil.entityIsNotLivingEntity(entity)) {
      return;
    }

    var livingAttacker = (LivingEntity) entity;
    float currentDamage = event.getNewDamage();
    if (!(currentDamage > 0.0F)) {
      return;
    }

    int stacks = EntropyIceStackService.getStacks(livingAttacker);
    if (stacks > 0) {
      currentDamage *= 1.0F + stacks * 0.03F;
    }

    if (livingAttacker instanceof Player player
        && isHighEntropyMainHandMelee(event.getSource(), player)) {
      currentDamage *= 2.0F;
    }

    event.setNewDamage(currentDamage);
  }

  private static boolean isHighEntropyMainHandMelee(DamageSource source, Player player) {
    var weapon = source.getWeaponItem();
    return PlayerUtil.playerIsEntropyIceDragon(player)
        && EntropyAttachmentHandler.getEntropy(player) > HIGH_ENTROPY_THRESHOLD
        && source.is(DamageTypes.PLAYER_ATTACK)
        && source.getEntity() == player
        && source.getDirectEntity() == player
        && weapon != null
        && !weapon.isEmpty();
  }
}
