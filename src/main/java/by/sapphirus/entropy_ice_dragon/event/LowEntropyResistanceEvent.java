package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyExperienceMath;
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
  private static final int GRACE_TICKS = 40;
  private static final String GRACE_TAG = Entropy_ice_dragon.MODID + ":low_entropy_fire_grace";

  // Exile's HIGHEST isolation must cancel before passive resistance observes the damage.
  @SubscribeEvent(priority = EventPriority.HIGH)
  public static void onIncomingDamage(LivingIncomingDamageEvent event) {
    if (event.getEntity().level().isClientSide
        || !(event.getEntity() instanceof Player player)
        || PlayerUtil.playerIsNotEntropyIceDragon(player)
        || !event.getSource().is(DamageTypeTags.IS_FIRE)) {
      return;
    }

    if (player.hasEffect(EIDEffects.THERMAL_SEAL_EFFECT)) {
      event.setCanceled(true);
      player.clearFire();
      spawnProtectionFeedback(player);
      return;
    }
    var resistance = player.getEffect(EIDEffects.LOW_ENTROPY_RESISTANCE_EFFECT);
    if (resistance == null) {
      return;
    }

    long level = Math.max(1L, (long) resistance.getAmplifier() + 1L);
    double threshold = ENTROPY_THRESHOLD_PER_LEVEL * level;
    double entropy = EntropyAttachmentHandler.getEntropy(player);
    float damage = event.getAmount();
    if (!Double.isFinite(entropy) || !Float.isFinite(damage) || damage <= 0.0F) {
      return;
    }
    if (entropy < threshold) {
      player.getPersistentData().putInt(GRACE_TAG, GRACE_TICKS);
      event.setCanceled(true);
      player.clearFire();
    } else {
      double multiplier =
          EntropyExperienceMath.fireDamageMultiplier(entropy, threshold, getGrace(player));
      if (multiplier >= 1.0) {
        return;
      }
      // Partial protection never grants the vanilla fire-resistance effect or extinguishes fire.
      event.setAmount((float) (damage * multiplier));
    }
    spawnProtectionFeedback(player);
  }

  public static void tickGrace(Player player) {
    if (player.level().isClientSide) {
      return;
    }
    var resistance = player.getEffect(EIDEffects.LOW_ENTROPY_RESISTANCE_EFFECT);
    if (!player.isAlive()
        || player.isRemoved()
        || PlayerUtil.playerIsNotEntropyIceDragon(player)
        || resistance == null) {
      clearGrace(player);
      return;
    }
    double entropy = EntropyAttachmentHandler.getEntropy(player);
    if (!Double.isFinite(entropy)) {
      clearGrace(player);
      return;
    }

    long level = Math.max(1L, (long) resistance.getAmplifier() + 1L);
    int remaining = getGrace(player);
    if (entropy < ENTROPY_THRESHOLD_PER_LEVEL * level) {
      if (remaining != GRACE_TICKS) {
        player.getPersistentData().putInt(GRACE_TAG, GRACE_TICKS);
      }
    } else if (remaining > 1) {
      player.getPersistentData().putInt(GRACE_TAG, remaining - 1);
    } else {
      clearGrace(player);
    }
  }

  public static void clearGrace(Player player) {
    player.getPersistentData().remove(GRACE_TAG);
  }

  public static void copyGrace(Player original, Player clone) {
    if (!clone.level().isClientSide) {
      int remaining = getGrace(original);
      if (remaining > 0) {
        clone.getPersistentData().putInt(GRACE_TAG, remaining);
      } else {
        clearGrace(clone);
      }
    }
  }

  private static int getGrace(Player player) {
    return Math.clamp(player.getPersistentData().getInt(GRACE_TAG), 0, GRACE_TICKS);
  }

  private static void spawnProtectionFeedback(Player player) {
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
