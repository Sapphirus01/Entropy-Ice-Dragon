package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyCoreService;
import by.sapphirus.entropy_ice_dragon.service.EntropyExperienceMath;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.EntropyIceScaleAppearance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyIceTenacityEvent {
  @SubscribeEvent(priority = EventPriority.LOW)
  public static void onDamage(LivingDamageEvent.Pre event) {
    if (!event.getEntity().level().isClientSide
        && event.getEntity() instanceof Player player
        && player.hasEffect(EIDEffects.ENTROPY_ICE_TENACITY_EFFECT)) {
      var damageTypeKey = event.getSource().typeHolder().unwrapKey();
      if (EntropyCoreService.isApplyingDamage(player)
          || (damageTypeKey.isPresent()
              && damageTypeKey.get().equals(EIDDamageTypes.ENTROPY_ICE_AVATAR))
          || EIDDamageTypes.isCondensationChaosIcicle(event.getSource())) {
        return;
      }
      float currentDamage = event.getNewDamage();
      float scale = player.getScale();
      if (!(currentDamage > 0.0F)
          || !Float.isFinite(currentDamage)
          || !(scale > 0.0F)
          || !Float.isFinite(scale)) {
        return;
      }

      event.setNewDamage(EntropyExperienceMath.tenacityDamage(currentDamage, scale));
      if (currentDamage <= 3 * scale) {
        spawnTierFeedback(player, 1);
      } else if (currentDamage <= 8 * scale) {
        spawnTierFeedback(player, 2);
      } else {
        spawnTierFeedback(player, 3);
      }
    }
  }

  private static void spawnTierFeedback(Player player, int tier) {
    if (!(player instanceof ServerPlayer serverPlayer)) {
      return;
    }
    Vector3f color =
        switch (tier) {
          case 1 -> new Vector3f(0.68F, 0.92F, 1.0F);
          case 2 -> new Vector3f(0.12F, 0.36F, 0.82F);
          default -> new Vector3f(0.42F, 0.06F, 0.58F);
        };
    double y = player.getY() + player.getBbHeight() * 0.55;
    int dustCount = 24 + tier * 10;
    float dustScale = 0.9F + tier * 0.15F;
    serverPlayer
        .serverLevel()
        .sendParticles(
            new DustParticleOptions(color, dustScale),
            player.getX(),
            y,
            player.getZ(),
            DragonVisualScale.particleCount(player, dustCount),
            player.getBbWidth() * 0.72,
            player.getBbHeight() * 0.42,
            player.getBbWidth() * 0.72,
            0.07 + tier * 0.02);
    serverPlayer
        .serverLevel()
        .sendParticles(
            switch (tier) {
              case 1 -> ParticleTypes.SNOWFLAKE;
              case 2 -> ParticleTypes.SCULK_CHARGE_POP;
              default -> ParticleTypes.REVERSE_PORTAL;
            },
            player.getX(),
            y,
            player.getZ(),
            DragonVisualScale.particleCount(player, 10 + tier * 6),
            player.getBbWidth() * 0.68,
            player.getBbHeight() * 0.4,
            player.getBbWidth() * 0.68,
            0.08 + tier * 0.015);
    if (tier == 3) {
      ItemStack fragmentStack = EntropyIceScaleAppearance.randomBurstStack(serverPlayer);
      serverPlayer
          .serverLevel()
          .sendParticles(
              new ItemParticleOption(ParticleTypes.ITEM, fragmentStack),
              player.getX(),
              y,
              player.getZ(),
              DragonVisualScale.particleCount(player, 14),
              player.getBbWidth() * 0.62,
              player.getBbHeight() * 0.36,
              player.getBbWidth() * 0.62,
              0.16);
    }
    EIDSoundscapes.playTenacityImpact(serverPlayer.serverLevel(), player.position(), tier);
  }
}
