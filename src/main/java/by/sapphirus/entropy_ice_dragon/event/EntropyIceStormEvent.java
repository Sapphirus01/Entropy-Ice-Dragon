package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.network.LeftClickEmptyPayload;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStormService;
import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceStormEvent {
  // 三种左键点击事件

  // 这个事件为什么在客户端生成实体呢？？？客户端生成实体会导致无法在游戏中显示
  @SubscribeEvent
  public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) { // 左键点击空气
    Level level = event.getLevel();
    Player player = event.getEntity();

    // 客户端：检查条件并发包到服务端
    if (level.isClientSide) {
      if (!ExileService.isExiled(player) && player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)) {
        // 发送包到服务端
        PacketDistributor.sendToServer(new LeftClickEmptyPayload());
      }
      return;
    }

    // 服务端：直接处理
    onLeftClick(event.getLevel(), event.getEntity());
  }

  // 这两个是正常的
  @SubscribeEvent
  public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) { // 左键点击方块
    onLeftClick(event.getLevel(), event.getEntity());
  }

  @SubscribeEvent
  public static void onLeftClickEntity(AttackEntityEvent event) { // 左键点击实体
    onLeftClick(event.getEntity().level(), event.getEntity());
  }

  // 服务端收包后调用
  public static void onServerLeftClickEmpty(ServerPlayer player) {
    EntropyIceStormService.tryAttack(player);
  }

  // 统一左键点击的逻辑
  private static void onLeftClick(Level level, Player player) {
    if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
      EntropyIceStormService.tryAttack(serverPlayer);
    }
  }
}
