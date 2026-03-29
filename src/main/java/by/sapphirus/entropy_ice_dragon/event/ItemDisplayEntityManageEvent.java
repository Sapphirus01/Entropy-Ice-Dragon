package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIceScaleItemDisplayEntity;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIceScaleItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIcicleItemDisplayEntity;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIcicleItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import java.util.Objects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class ItemDisplayEntityManageEvent {

  // 玩家退出游戏时，销毁所有物品展示实体
  @SubscribeEvent
  public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
    Player player = event.getEntity();
    OrbitingEntropyIcicleItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    OrbitingEntropyIceScaleItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
  }

  // 玩家加入游戏时，按照效果重新生成物品展示实体
  @SubscribeEvent
  public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
    Player player = event.getEntity();
    if (player.hasEffect(EIDEffects.ENTROPYICESTORM_EFFECT)) {
      OrbitingEntropyIcicleItemDisplayEntity display =
          OrbitingEntropyIcicleItemDisplayManager.getInstance()
              .createRandomOrbitingItem(
                  player,
                  Objects.requireNonNull(player.getServer()).getLevel(player.level().dimension()),
                  EIDItems.ENTROPY_ICICLE.get().getDefaultInstance(),
                  2,
                  0.2);
    }
    if (player.hasEffect(EIDEffects.ENTROPYICESCALE_EFFECT)) {
      OrbitingEntropyIceScaleItemDisplayEntity display =
          OrbitingEntropyIceScaleItemDisplayManager.getInstance()
              .createOrbitingItem(
                  player,
                  Objects.requireNonNull(player.getServer()).getLevel(player.level().dimension()),
                  EIDItems.ENTROPY_ICICLE.get().getDefaultInstance(),
                  1,
                  0.15);
    }
  }
}
