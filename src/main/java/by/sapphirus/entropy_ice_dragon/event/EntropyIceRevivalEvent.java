package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.List;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceRevivalEvent {
  @SubscribeEvent
  public static void onEntropyIceDragonDeath(LivingDeathEvent event) {
    // 当实体死亡时，倘若实体是玩家、玩家是熵冰龙、玩家有熵冰回魂效果、计时器小于等于0，那么取消死亡事件并重置计时器
    if (event.getEntity() instanceof Player player
        && PlayerUtil.playerIsEntropyIceDragon(player)
        && player.hasEffect(EIDEffects.ENTROPY_ICE_REVIVAL_EFFECT)
        && player.getData(EIDAttachments.ENTROPY_ICE_REVIVAL_TIMER) <= 0) {
      event.setCanceled(true);
      player.setHealth(10 * player.getScale());
      player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1800, (int) player.getScale()));
      player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0));
      player.addEffect(
          new MobEffectInstance(MobEffects.REGENERATION, 300, (int) player.getScale() / 2));
      player.setData(EIDAttachments.ENTROPY, 0.0);

      // 获取一定范围内的所有实体
      AABB area = player.getBoundingBox().inflate(10 * Math.sqrt(player.getScale()));
      List<Entity> entityList =
          player
              .level()
              .getEntities(
                  player,
                  area,
                  entity -> {
                    return entity instanceof LivingEntity;
                  });

      for (Entity entity : entityList) {
        if (entity instanceof LivingEntity livingEntity) {
          livingEntity.addEffect(
              new MobEffectInstance(EIDEffects.TIME_STOP_EFFECT, (int) player.getScale() * 40, 0));
        }
      }

      player.setData(EIDAttachments.ENTROPY_ICE_REVIVAL_TIMER, 12000);

      // 设置自定义复活标记，供 Mixin 识别
      player.setData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL, true);

      // 向客户端发送图腾动画包，顺带强制同步属性
      if (player instanceof ServerPlayer serverPlayer) {
        // 手动同步到客户端
        serverPlayer.syncData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL);
        // 发送图腾动画包
        serverPlayer.connection.send(new ClientboundEntityEventPacket(serverPlayer, (byte) 35));
      }
    }
  }
}
