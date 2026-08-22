package by.sapphirus.entropy_ice_dragon.particle;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class EIDParticles {
  public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
      DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, Entropy_ice_dragon.MODID);

  public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FADE_IN_SNOWFLAKE =
      PARTICLE_TYPES.register("fade_in_snowflake", () -> new SimpleParticleType(false));
  public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ENTROPY_CHAOS_BREATH =
      PARTICLE_TYPES.register("entropy_chaos_breath", () -> new SimpleParticleType(false));
  public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ENTROPY_EXILE_BREATH =
      PARTICLE_TYPES.register("entropy_exile_breath", () -> new SimpleParticleType(false));

  public static void register(IEventBus eventBus) {
    PARTICLE_TYPES.register(eventBus);
  }
}
