package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import by.sapphirus.entropy_ice_dragon.utils.EntityUtil;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIcePowerEvent {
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

    event.setNewDamage(currentDamage);
  }
}
