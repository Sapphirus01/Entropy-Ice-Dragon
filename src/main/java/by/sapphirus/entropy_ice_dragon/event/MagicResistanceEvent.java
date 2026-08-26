package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class MagicResistanceEvent {
  private static final String MINECRAFT_NAMESPACE = "minecraft";
  private static final double REDUCTION_PER_LEVEL = 0.10;
  private static final double MAX_REDUCTION = 0.40;

  @SubscribeEvent(priority = EventPriority.HIGH)
  public static void onDamage(LivingDamageEvent.Pre event) {
    if (event.getEntity().level().isClientSide) {
      return;
    }

    float currentDamage = event.getNewDamage();
    if (!(currentDamage > 0.0F)) {
      return;
    }

    var resistance = event.getEntity().getEffect(EIDEffects.MAGIC_RESISTANCE_EFFECT);
    if (resistance == null) {
      return;
    }

    var damageTypeKey = event.getSource().typeHolder().unwrapKey();
    if (damageTypeKey.isEmpty()
        || damageTypeKey.get().equals(EIDDamageTypes.ENTROPY_ICE_AVATAR)
        || EIDDamageTypes.isCondensationChaosIcicle(event.getSource())) {
      return;
    }

    ResourceKey<DamageType> key = damageTypeKey.get();
    if (!isMagicDamage(key)) {
      return;
    }

    long level = (long) resistance.getAmplifier() + 1L;
    double reduction = Math.clamp(level * REDUCTION_PER_LEVEL, 0.0, MAX_REDUCTION);
    event.setNewDamage(currentDamage * (float) (1.0 - reduction));
    if (event.getEntity() instanceof ServerPlayer player) {
      player
          .serverLevel()
          .sendParticles(
              new DustParticleOptions(new Vector3f(0.32F, 0.46F, 0.92F), 0.65F),
              player.getX(),
              player.getY() + player.getBbHeight() * 0.55,
              player.getZ(),
              DragonVisualScale.particleCount(player, 6),
              player.getBbWidth() * 0.45,
              player.getBbHeight() * 0.3,
              player.getBbWidth() * 0.45,
              0.025);
    }
  }

  private static boolean isMagicDamage(ResourceKey<DamageType> key) {
    return key.equals(DamageTypes.MAGIC)
        || key.equals(DamageTypes.INDIRECT_MAGIC)
        || !key.location().getNamespace().equals(MINECRAFT_NAMESPACE);
  }
}
