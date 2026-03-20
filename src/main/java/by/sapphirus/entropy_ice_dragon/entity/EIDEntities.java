package by.sapphirus.entropy_ice_dragon.entity;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIceProjectileEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class EIDEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Entropy_ice_dragon.MODID);

    public static final Supplier<EntityType<EntropyIceProjectileEntity>> ENTROPY_ICE_PROJECTILE =
            ENTITY_TYPES.register("entropy_ice_projectile", () -> EntityType.Builder.<EntropyIceProjectileEntity>of(EntropyIceProjectileEntity::new, MobCategory.MISC)
                    .sized(0.5f, 1.15f).build("entropy_ice_projectile"));

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}
