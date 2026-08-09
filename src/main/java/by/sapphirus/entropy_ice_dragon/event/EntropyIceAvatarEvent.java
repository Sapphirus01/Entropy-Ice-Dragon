package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIceAvatarEffect;
import by.sapphirus.entropy_ice_dragon.utils.EventUtil;
import by.sapphirus.entropy_ice_dragon.utils.FunctionUtil;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

@Slf4j
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceAvatarEvent {
  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onDamage(LivingDamageEvent.Pre event) {
    if (event.getEntity().level().isClientSide || EventUtil.entityEvenNotHasPlayer(event)) {
      return;
    }

    var player = EventUtil.getPlayerFromEntityEvent(event);
    // 存储当前事件阶段仍待扣除的伤害，并取消此次伤害
    if (player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)
        && !player.getData(EIDAttachments.ENTROPY_ICE_AVATAR_ONHURT)) {
      float remainingDamage = event.getNewDamage();
      if (remainingDamage > 0) {
        float accumulatedDamage =
            remainingDamage + player.getData(EIDAttachments.ENTROPY_ICE_AVATAR_DAMAGE);
        player.setData(EIDAttachments.ENTROPY_ICE_AVATAR_DAMAGE, accumulatedDamage);
      }
      event.setNewDamage(0);
    }
  }

  // 为了避免damage混用，把伤害事件和移除效果事件写在一个类里
  @SubscribeEvent
  public static void Remove(MobEffectEvent.Remove event) {
    if (event.getEntity().level().isClientSide || EventUtil.entityEvenNotHasPlayer(event)) {
      return;
    }

    Optional.ofNullable(event.getEffectInstance())
        .filter(
            mobEffectInstance ->
                mobEffectInstance.getEffect().value() instanceof EntropyIceAvatarEffect)
        .map(MobEffectInstance::getAmplifier)
        .map(FunctionUtil::add1)
        .ifPresent(
            augmentedAmplifier -> {
              var player = EventUtil.getPlayerFromEntityEvent(event);
              player.setData(EIDAttachments.ENTROPY_ICE_AVATAR_ONHURT, true);

              var damage = player.getData(EIDAttachments.ENTROPY_ICE_AVATAR_DAMAGE);
              var entropyIceAvatarDamageSource =
                  new DamageSource(
                      player
                          .registryAccess()
                          .registryOrThrow(Registries.DAMAGE_TYPE)
                          .getHolderOrThrow(EIDDamageTypes.ENTROPY_ICE_AVATAR));
              player.hurt(entropyIceAvatarDamageSource, damage * (1 - augmentedAmplifier * 0.15f));
              clearTemporaryState(player);

              if (log.isDebugEnabled()) {
                log.debug("Get damage when EntropyIceAvatarEffect is removed: {}", damage);
              }
            });
  }

  @SubscribeEvent
  public static void Expired(MobEffectEvent.Expired event) {
    if (event.getEntity().level().isClientSide || EventUtil.entityEvenNotHasPlayer(event)) {
      return;
    }

    Optional.ofNullable(event.getEffectInstance())
        .filter(
            mobEffectInstance ->
                mobEffectInstance.getEffect().value() instanceof EntropyIceAvatarEffect)
        .map(MobEffectInstance::getAmplifier)
        .map(FunctionUtil::add1)
        .ifPresent(
            augmentedAmplifier -> {
              var player = EventUtil.getPlayerFromEntityEvent(event);
              player.setData(EIDAttachments.ENTROPY_ICE_AVATAR_ONHURT, true);

              var damage = player.getData(EIDAttachments.ENTROPY_ICE_AVATAR_DAMAGE);
              var entropyIceAvatarDamageSource =
                  new DamageSource(
                      player
                          .registryAccess()
                          .registryOrThrow(Registries.DAMAGE_TYPE)
                          .getHolderOrThrow(EIDDamageTypes.ENTROPY_ICE_AVATAR));
              player.hurt(entropyIceAvatarDamageSource, damage * (1 - augmentedAmplifier * 0.15f));
              clearTemporaryState(player);

              if (log.isDebugEnabled()) {
                log.debug("Get damage when EntropyIceAvatarEffect is expired: {}", damage);
              }
            });
  }

  private static void clearTemporaryState(net.minecraft.world.entity.player.Player player) {
    player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_ENTROPY_ICE_AMPLIFIER);
    player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_DAMAGE);
    player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_ONHURT);
  }
}
