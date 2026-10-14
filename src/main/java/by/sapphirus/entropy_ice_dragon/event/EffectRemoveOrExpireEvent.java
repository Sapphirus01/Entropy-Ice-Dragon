package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.*;
import by.sapphirus.entropy_ice_dragon.service.EntropyChaosBreathService;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStormService;
import by.sapphirus.entropy_ice_dragon.service.EntropyReverseScaleService;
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
        .ifPresent(
            mobEffectInstance -> {
              if (!(mobEffectInstance.getEffect().value() instanceof EntropyIceStormEffect)) {
                onEffectRemovedOrExpired(event.getEntity(), mobEffectInstance);
              }
            });
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onStormExpired(MobEffectEvent.Expired event) {
    MobEffectInstance effect = event.getEffectInstance();
    if (effect != null
        && effect.getEffect().value() instanceof EntropyIceStormEffect
        && event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
      EntropyIceStormService.onEffectExpired(player);
    }
  }

  @SubscribeEvent
  public static void Remove(MobEffectEvent.Remove event) {
    Optional.ofNullable(event.getEffectInstance())
        .ifPresent(
            mobEffectInstance -> onEffectRemovedOrExpired(event.getEntity(), mobEffectInstance));
  }

  public static void onEffectRemovedOrExpired(
      LivingEntity livingEntity, MobEffectInstance mobEffectInstance) {
    if (livingEntity.level().isClientSide) {
      return;
    }
    // 移除“熵冰鳞”时执行
    if (mobEffectInstance.getEffect().value() instanceof EntropyIceScaleEffect
        && livingEntity instanceof net.minecraft.server.level.ServerPlayer player) {
      EntropyReverseScaleService.requestRestore(player);
    }
    // 移除“放逐”时执行
    if (mobEffectInstance.getEffect().value() instanceof ExileEffect) {
      ExileService.onRemovalScheduled(livingEntity);
    }
    // 移除“熵冰风暴”时执行
    if (mobEffectInstance.getEffect().value() instanceof EntropyIceStormEffect
        && livingEntity instanceof Player player) {
      EntropyIceStormService.clearState(player);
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
