package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.TimeStopService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.List;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceRevivalEvent {
  @SubscribeEvent
  public static void onEntropyIceDragonDeath(LivingDeathEvent event) {
    if (event.getEntity() instanceof ServerPlayer player
        && PlayerUtil.playerIsEntropyIceDragon(player)
        && player.hasEffect(EIDEffects.ENTROPY_ICE_REVIVAL_EFFECT)
        && player.getData(EIDAttachments.ENTROPY_ICE_REVIVAL_TIMER) <= 0) {
      event.setCanceled(true);
      player.setHealth(10 * player.getScale());
      player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1800, (int) player.getScale()));
      player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0));
      player.addEffect(
          new MobEffectInstance(MobEffects.REGENERATION, 300, (int) player.getScale() / 2));
      EntropyAttachmentHandler.setEntropy(player, 0.0);

      AABB area = player.getBoundingBox().inflate(10 * Math.sqrt(player.getScale()));
      List<Entity> entityList =
          player.level().getEntities(player, area, entity -> entity instanceof LivingEntity);
      for (Entity entity : entityList) {
        if (entity instanceof LivingEntity livingEntity) {
          TimeStopService.apply(
              livingEntity,
              (int) player.getScale() * 40,
              1,
              EntropyAttachmentHandler.EntropyRange.LOW);
        }
      }

      player.setData(EIDAttachments.ENTROPY_ICE_REVIVAL_TIMER, 12000);
      player.setData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL, true);
      player.connection.send(new ClientboundEntityEventPacket(player, (byte) 35));
      // Network order lets the animation observe true before the server synchronizes false.
      player.setData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL, false);
    }
  }
}
