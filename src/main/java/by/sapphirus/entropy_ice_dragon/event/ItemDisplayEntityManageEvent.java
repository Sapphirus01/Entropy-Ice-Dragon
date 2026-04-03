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
import net.minecraft.world.phys.Vec3;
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
    if (player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)) {
        for (int i = 0; i < 11; i++) {
            OrbitingEntropyIcicleItemDisplayEntity display =
                    OrbitingEntropyIcicleItemDisplayManager.getInstance()
                            .createRandomOrbitingItem(
                                    player,
                                    Objects.requireNonNull(player.getServer()).getLevel(player.level().dimension()),
                                    EIDItems.ENTROPY_ICICLE.get().getDefaultInstance(),
                                    7 * Math.sqrt(player.getScale()),
                                    0.2);

        }
    }
    if (player.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT)) {
        int amplifier = player.getEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT).getAmplifier();
        double angle = Math.PI * 2 / (amplifier + 1);
        for (int i = 1; i <= amplifier + 1; i++) {
            Vec3 startOffset = new Vec3(1, 0, 0).scale(Math.sin(angle * i)).add(new Vec3(0, 0, 1).scale(Math.cos(angle * i))).normalize();
            OrbitingEntropyIceScaleItemDisplayEntity display =
                    OrbitingEntropyIceScaleItemDisplayManager.getInstance()
                            .createOrbitingItem(
                                    player,
                                    Objects.requireNonNull(player.getServer()).getLevel(player.level().dimension()),
                                    EIDItems.ENTROPY_ICICLE.get().getDefaultInstance(),
                                    startOffset,
                                    3.2 * Math.sqrt(player.getScale()),
                                    0.15,
                                    angle * 0.7 * i);
        }
    }
  }
}
