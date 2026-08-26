package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class LowEntropyResistanceEvent {
  private static final double ENTROPY_THRESHOLD_PER_LEVEL = 2.0;

  // Exile's HIGHEST isolation must cancel before passive resistance observes the damage.
  @SubscribeEvent(priority = EventPriority.HIGH)
  public static void onIncomingDamage(LivingIncomingDamageEvent event) {
    if (event.getEntity().level().isClientSide
        || !(event.getEntity() instanceof Player player)
        || PlayerUtil.playerIsNotEntropyIceDragon(player)
        || !event.getSource().is(DamageTypeTags.IS_FIRE)) {
      return;
    }

    var resistance = player.getEffect(EIDEffects.LOW_ENTROPY_RESISTANCE_EFFECT);
    if (resistance == null) {
      return;
    }

    long level = Math.max(1L, (long) resistance.getAmplifier() + 1L);
    double threshold = ENTROPY_THRESHOLD_PER_LEVEL * level;
    if (EntropyAttachmentHandler.getEntropy(player) < threshold) {
      event.setCanceled(true);
      player.clearFire();
      if (player instanceof ServerPlayer serverPlayer) {
        double y = player.getY() + player.getBbHeight() * 0.5;
        serverPlayer
            .serverLevel()
            .sendParticles(
                new DustParticleOptions(new Vector3f(0.72F, 0.94F, 1.0F), 0.8F),
                player.getX(),
                y,
                player.getZ(),
                DragonVisualScale.particleCount(player, 12),
                player.getBbWidth() * 0.55,
                player.getBbHeight() * 0.35,
                player.getBbWidth() * 0.55,
                0.06);
        serverPlayer
            .serverLevel()
            .sendParticles(
                ParticleTypes.SNOWFLAKE,
                player.getX(),
                y,
                player.getZ(),
                DragonVisualScale.particleCount(player, 7),
                player.getBbWidth() * 0.45,
                player.getBbHeight() * 0.3,
                player.getBbWidth() * 0.45,
                0.04);
      }
    }
  }
}
