package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.ExileEffect;
import by.sapphirus.entropy_ice_dragon.entity.custom.*;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStormService;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceTimelineService;
import by.sapphirus.entropy_ice_dragon.service.EntropyReverseScaleService;
import by.sapphirus.entropy_ice_dragon.utils.EntropyIceScaleAppearance;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class ItemDisplayEntityManageEvent {

  // 玩家退出游戏时，销毁所有物品展示实体
  @SubscribeEvent
  public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) {
      return;
    }
    OrbitingEntropyIcicleItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(player);
    OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
  }

  // 玩家加入游戏时，按照效果重新生成物品展示实体
  @SubscribeEvent
  public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) {
      return;
    }
    if (player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)) {
      EntropyIceStormService.reconcileDisplays(player);
    }
    if (player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)) {
      EntropyReverseScaleService.reconcileDisplay(player);
    }

    if (player.hasEffect(EIDEffects.TIMELINE_EFFECT)) {
      EntropyIceTimelineService.reconcileDisplays(player);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(player);
      EntropyIceStormService.reconcileDisplays(player);
      EntropyReverseScaleService.reconcileDisplay(player);
      EntropyIceTimelineService.reconcileDisplays(player);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onPlayerCloneAppearance(PlayerEvent.Clone event) {
    if (event.getEntity() instanceof ServerPlayer clone
        && event.getOriginal() instanceof ServerPlayer original) {
      // Copy before the LOWEST attachment/display handlers rebuild the orbiting scales.
      EntropyIceScaleAppearance.copyForClone(original, clone, event.isWasDeath());
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerClone(PlayerEvent.Clone event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(player);
      if (!event.isWasDeath()) {
        EntropyIceStormService.reconcileDisplays(player);
        EntropyReverseScaleService.reconcileDisplay(player);
        EntropyIceTimelineService.reconcileDisplays(player);
      } else {
        OrbitingEntropyIcicleItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
      }
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerDeath(LivingDeathEvent event) {
    if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
      OrbitingEntropyIcicleItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
      OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(player);
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    }
  }

  @SubscribeEvent
  public static void onExileAdded(MobEffectEvent.Added event) {
    MobEffectInstance effect = event.getEffectInstance();
    if (event.getEntity() instanceof ServerPlayer player
        && effect != null
        && effect.getEffect().value() instanceof ExileEffect) {
      OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroy(player);
      OrbitingMirrorImageItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    }
  }

  @SubscribeEvent
  public static void onExileRemoved(MobEffectEvent.Remove event) {
    scheduleReconcileAfterExile(event.getEntity(), event.getEffectInstance());
  }

  @SubscribeEvent
  public static void onExileExpired(MobEffectEvent.Expired event) {
    scheduleReconcileAfterExile(event.getEntity(), event.getEffectInstance());
  }

  private static void scheduleReconcileAfterExile(
      net.minecraft.world.entity.LivingEntity entity, MobEffectInstance effect) {
    if (entity instanceof ServerPlayer player
        && effect != null
        && effect.getEffect().value() instanceof ExileEffect
        && player.getServer() != null) {
      player
          .getServer()
          .execute(
              () -> {
                EntropyReverseScaleService.reconcileDisplay(player);
                EntropyIceTimelineService.reconcileDisplays(player);
              });
    }
  }
}
