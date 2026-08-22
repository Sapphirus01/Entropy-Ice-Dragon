package by.sapphirus.entropy_ice_dragon.client.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.client.particle.EntropyChaosBreathParticle;
import by.sapphirus.entropy_ice_dragon.client.particle.EntropyExileBreathParticle;
import by.sapphirus.entropy_ice_dragon.client.particle.FadeInSnowflakeParticle;
import by.sapphirus.entropy_ice_dragon.particle.EIDParticles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EIDParticleProvidersEvent {
  private EIDParticleProvidersEvent() {}

  @SubscribeEvent
  public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
    event.registerSpriteSet(
        EIDParticles.FADE_IN_SNOWFLAKE.get(), FadeInSnowflakeParticle.Provider::new);
    event.registerSpriteSet(
        EIDParticles.ENTROPY_CHAOS_BREATH.get(), EntropyChaosBreathParticle.Provider::new);
    event.registerSpriteSet(
        EIDParticles.ENTROPY_EXILE_BREATH.get(), EntropyExileBreathParticle.Provider::new);
  }
}
