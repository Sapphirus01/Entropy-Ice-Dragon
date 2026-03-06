package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIceAvatarEffect;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.apache.commons.lang3.tuple.ImmutablePair;

@Slf4j
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceAvatarEvent {
  // 倘若有多个玩家，那么每一个玩家的damage是单独计算的还是只有一个统一的damage（？）
  private static final Map<UUID, Float> playerUuidVsDamage = new HashMap<>();
  // TODO: 2026/03/07 记录伤害来源是没有必要的。后续新建一个专门属于熵冰龙此效果的伤害源。
  private static final Map<UUID, DamageSource> playerUuidVsDamageSource = new HashMap<>();
  // “熵冰化身”结束时造成伤害标签
  private static final Map<UUID, Boolean> playerUuidVsOnHurt = new HashMap<>();

  @SubscribeEvent
  public static void onDamage(LivingDamageEvent.Pre event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }
    var playerUuid = player.getUUID();
    playerUuidVsDamageSource.put(playerUuid, event.getSource());

    // 存储原始伤害，并取消此次伤害
    if (player.hasEffect(EIDEffects.ENTROPYICEAVATAR_EFFECT)
        && Objects.isNull(playerUuidVsOnHurt.get(playerUuid))) {
      playerUuidVsDamage.putIfAbsent(playerUuid, 0f);
      playerUuidVsDamage.compute(
          playerUuid, (uuid, oldDamage) -> oldDamage + event.getOriginalDamage());
      event.setNewDamage(0);
    }
  }

  // 为了避免damage混用，把伤害事件和移除效果事件写在一个类里
  @SubscribeEvent
  public static void Remove(MobEffectEvent.Remove event) {
    Optional.of(event)
        .filter(e -> e.getEntity() instanceof Player)
        .map(MobEffectEvent.Remove::getEffectInstance)
        .map(
            mobEffectInstance -> ImmutablePair.of(mobEffectInstance, mobEffectInstance.getEffect()))
        .filter(pair -> pair.getRight().value() instanceof EntropyIceAvatarEffect)
        .map(ImmutablePair::getLeft)
        .map(MobEffectInstance::getAmplifier)
        .ifPresent(
            amplifier -> {
              Player player = (Player) event.getEntity();
              var playerUuid = player.getUUID();

              playerUuidVsOnHurt.put(playerUuid, true);
              var damageSource = playerUuidVsDamageSource.get(playerUuid);
              var damage = playerUuidVsDamage.get(playerUuid);
              player.hurt(damageSource, damage * (1 - (amplifier + 1) * 0.15f));
              playerUuidVsDamage.put(playerUuid, 0f);
              playerUuidVsOnHurt.put(playerUuid, false);

              log.debug("Damage: {}", damage);
            });
  }

  @SubscribeEvent
  public static void Expired(MobEffectEvent.Expired event) {
    Optional.of(event)
        .filter(e -> e.getEntity() instanceof Player)
        .map(MobEffectEvent.Expired::getEffectInstance)
        .map(
            mobEffectInstance -> ImmutablePair.of(mobEffectInstance, mobEffectInstance.getEffect()))
        .filter(pair -> pair.getRight().value() instanceof EntropyIceAvatarEffect)
        .map(ImmutablePair::getLeft)
        .map(MobEffectInstance::getAmplifier)
        .ifPresent(
            amplifier -> {
              Player player = (Player) event.getEntity();
              var playerUuid = player.getUUID();

              playerUuidVsOnHurt.put(playerUuid, true);
              var damageSource = playerUuidVsDamageSource.get(playerUuid);
              var damage = playerUuidVsDamage.get(playerUuid);
              player.hurt(damageSource, damage * (1 - (amplifier + 1) * 0.15f));
              playerUuidVsDamage.put(playerUuid, 0f);
              playerUuidVsOnHurt.put(playerUuid, false);

              log.debug("Damage: {}", damage);
            });
  }
}
