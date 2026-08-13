package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity.GameplaySource;
import by.sapphirus.entropy_ice_dragon.network.LeftClickEmptyPayload;
import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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
    onLeftClick(player.level(), player);
  }

  // 统一左键点击的逻辑
  private static void onLeftClick(Level level, Player player) {
    // 只在服务端生成弹射物
    if (!(level instanceof ServerLevel serverLevel)) {
      return;
    }

    if (!ExileService.isExiled(player)
        && player.isAlive()
        && !player.isSpectator()
        && player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)
        && player.getData(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK)) {
      // 根据玩家的熵冰效果等级，得到一个弹射物数量的随机数
      int storedStacks =
          Math.max(0, player.getData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT));
      int count = storedStacks / 2 + 2;
      int randomCount = serverLevel.getRandom().nextInt(count) + 2;
      spawnRandomProjectile(serverLevel, player, randomCount);
      player.setData(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK, false);
    }
  }

  // 随机生成弹射物方法
  private static void spawnRandomProjectile(ServerLevel level, Player player, int count) {
    // 扇形角度和半径
    float fanAngel = 180f;
    float radius = 6f;

    // 获取玩家的看向方向
    Vec3 lookAngle = player.getLookAngle();
    double baseYaw = Math.atan2(lookAngle.x, lookAngle.z); // 转换为弧度

    // 计算扇形范围
    double minAngle = baseYaw - Math.toRadians(fanAngel / 2);
    double maxAngle = baseYaw + Math.toRadians(fanAngel / 2);

    for (int i = 0; i < count; i++) {
      // 在扇形角度范围内随机
      double randomAngle = minAngle + level.getRandom().nextDouble() * (maxAngle - minAngle);

      // 在半径范围内随机
      double randomRadius = radius * level.getRandom().nextDouble();

      double offsetX = Math.sin(randomAngle) * randomRadius;
      double offsetZ = Math.cos(randomAngle) * randomRadius;

      // 高度可以随机微调
      double randomYOffset = level.getRandom().nextDouble() - 0.5; // ±0.5格的高度变化

      double spawnX = player.getX() + offsetX;
      double spawnY = player.getY() + player.getEyeHeight() + randomYOffset;
      double spawnZ = player.getZ() + offsetZ;

      EntropyIcicleEntity.spawn(
          level, player, new Vec3(spawnX, spawnY, spawnZ), GameplaySource.STORM);
    }
  }
}
