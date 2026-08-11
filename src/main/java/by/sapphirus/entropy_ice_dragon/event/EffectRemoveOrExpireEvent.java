package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.effect.*;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIceScaleItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIcicleItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingMirrorImageItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.service.EntropyChaosBreathService;
import by.sapphirus.entropy_ice_dragon.service.ExileService;
import java.util.Optional;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

// 关键注解：告诉NeoForge这个类需要订阅事件
// modid：你的模组ID
// bus：事件总线类型，GAME总线用于游戏逻辑相关事件
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EffectRemoveOrExpireEvent {
  // 关键注解：标记这是一个事件处理方法
  @SubscribeEvent
  public static void Expired(MobEffectEvent.Expired event) {
    Optional.ofNullable(event.getEffectInstance())
        .ifPresent(mobEffectInstance -> onEffectExpired(event.getEntity(), mobEffectInstance));
  }

  @SubscribeEvent
  public static void Remove(MobEffectEvent.Remove event) {
    Optional.ofNullable(event.getEffectInstance())
        .ifPresent(mobEffectInstance -> onEffectExpired(event.getEntity(), mobEffectInstance));
  }

  public static void onEffectExpired(
      LivingEntity livingEntity, MobEffectInstance mobEffectInstance) {
    if (livingEntity.level().isClientSide) {
      return;
    }
    // 移除“熵冰鳞”时执行
    if (mobEffectInstance.getEffect().value() instanceof EntropyIceScaleEffect entropyIceScaleEffect
        && livingEntity instanceof Player player) {
      entropyIceScaleEffect.onEffectRemoveOrExpired(livingEntity);
      OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    }
    // 移除“放逐”时执行
    if (mobEffectInstance.getEffect().value() instanceof ExileEffect) {
      ExileService.onRemovalScheduled(livingEntity);
    }
    // 移除“熵冰风暴”时执行
    if (mobEffectInstance.getEffect().value() instanceof EntropyIceStormEffect
        && livingEntity instanceof Player player) {
      OrbitingEntropyIcicleItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
      player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK);
      player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT);
    }
    // 移除“时间线”时执行
    if (mobEffectInstance.getEffect().value() instanceof TimelineEffect
        && livingEntity instanceof Player player) {
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
      player.removeData(EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER);
    }
    // 熵乱冰息控制效果停止刷新后，清理纯瞬时引导会话和扫描缓存。
    if (mobEffectInstance.getEffect().value() instanceof EntropyTimeEffect
        && livingEntity instanceof Player player) {
      EntropyChaosBreathService.stop(player.getUUID());
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void cleanupExpiredTimeStop(MobEffectEvent.Expired event) {
    cleanupTimeStop(event.getEntity(), event.getEffectInstance());
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void cleanupRemovedTimeStop(MobEffectEvent.Remove event) {
    cleanupTimeStop(event.getEntity(), event.getEffectInstance());
  }

  private static void cleanupTimeStop(
      LivingEntity livingEntity, MobEffectInstance mobEffectInstance) {
    if (!livingEntity.level().isClientSide
        && mobEffectInstance != null
        && mobEffectInstance.getEffect().value() instanceof TimeStopEffect) {
      TimeStopEffect.onEffectRemoveOrExpired(livingEntity);
    }
  }
}
