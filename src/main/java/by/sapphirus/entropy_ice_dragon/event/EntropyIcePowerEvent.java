package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.utils.EntityUtil;
import by.sapphirus.entropy_ice_dragon.utils.FunctionUtil;
import java.util.Optional;
import net.minecraft.world.effect.MobEffectInstance;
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
    // 在EntityUtil.entityIsNotLivingEntity(entity)判断中已经确定了entity不为null
    Optional.ofNullable(livingAttacker.getEffect(EIDEffects.ENTROPY_ICE_EFFECT))
        .map(MobEffectInstance::getAmplifier)
        .map(FunctionUtil::add1)
        .map(augmentedAmplifier -> event.getOriginalDamage() * (1 + augmentedAmplifier * 0.05f))
        .ifPresent(event::setNewDamage);
  }
}
