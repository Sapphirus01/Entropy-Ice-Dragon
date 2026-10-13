package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.LegacyAttachmentSyncService;
import by.sapphirus.entropy_ice_dragon.service.TimeStopService;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.EntropyIceScaleAppearance;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.joml.Vector3f;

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
      LegacyAttachmentSyncService.forceSync(player);
      spawnRevivalBurst(player);
      player.connection.send(new ClientboundEntityEventPacket(player, (byte) 35));
      // Network order lets the animation observe true before the server synchronizes false.
      player.setData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL, false);
      LegacyAttachmentSyncService.forceSync(player);
    }
  }

  private static void spawnRevivalBurst(ServerPlayer player) {
    double y = player.getY() + player.getBbHeight() * 0.55;
    double rangeMultiplier = DragonVisualScale.particleRangeMultiplier(player);
    DustParticleOptions dust = new DustParticleOptions(new Vector3f(0.48F, 0.84F, 1.0F), 1.0F);
    ItemStack scale = EntropyIceScaleAppearance.randomBurstStack(player);
    ItemParticleOption scaleFragments = new ItemParticleOption(ParticleTypes.ITEM, scale);
    player
        .serverLevel()
        .sendParticles(
            dust,
            player.getX(),
            y,
            player.getZ(),
            DragonVisualScale.particleCount(player, 42),
            0.9 * rangeMultiplier,
            0.7 * rangeMultiplier,
            0.9 * rangeMultiplier,
            0.12 * rangeMultiplier);
    player
        .serverLevel()
        .sendParticles(
            ParticleTypes.SNOWFLAKE,
            player.getX(),
            y,
            player.getZ(),
            DragonVisualScale.particleCount(player, 28),
            0.85 * rangeMultiplier,
            0.65 * rangeMultiplier,
            0.85 * rangeMultiplier,
            0.11 * rangeMultiplier);
    player
        .serverLevel()
        .sendParticles(
            scaleFragments,
            player.getX(),
            y,
            player.getZ(),
            DragonVisualScale.particleCount(player, 14),
            0.75 * rangeMultiplier,
            0.55 * rangeMultiplier,
            0.75 * rangeMultiplier,
            0.16 * rangeMultiplier);
  }
}
