package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIceStackService;
import by.sapphirus.entropy_ice_dragon.utils.EntityUtil;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIcePowerEvent {
  @SubscribeEvent
  public static void onAttack(LivingDamageEvent.Pre event) {
    var entity = event.getSource().getEntity();
    if (EntityUtil.entityIsNotLivingEntity(entity)) {
      return;
    }

    var livingAttacker = (LivingEntity) entity;
    if (livingAttacker.level().isClientSide) {
      return;
    }
    int stacks = EntropyIceStackService.getStacks(livingAttacker);
    if (stacks > 0) {
      event.setNewDamage(event.getOriginalDamage() * (1 + stacks * 0.05f));
    }
  }
}
