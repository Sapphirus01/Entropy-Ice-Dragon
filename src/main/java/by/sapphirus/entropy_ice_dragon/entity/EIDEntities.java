package by.sapphirus.entropy_ice_dragon.entity;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class EIDEntities {
  public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
      DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Entropy_ice_dragon.MODID);

  public static final Supplier<EntityType<EntropyIcicleEntity>> ENTROPY_ICICLE =
      ENTITY_TYPES.register(
          "entropy_icicle",
          () ->
              EntityType.Builder.<EntropyIcicleEntity>of(EntropyIcicleEntity::new, MobCategory.MISC)
                  .sized(0.5f, 1.15f)
                  .build("entropy_icicle"));

  public static void register(IEventBus eventBus) {
    ENTITY_TYPES.register(eventBus);
  }
}
