package by.sapphirus.entropy_ice_dragon.sound;


import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.DeferredSoundType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class EIDSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Entropy_ice_dragon.MODID);

    // 注册“熵冰锥生成”声音
    public static final Supplier<SoundEvent> ENTROPY_ICICLE_GENERATION = registerSoundEvent("entropy_icicle_generation");
    // 注册“熵冰锥发射”声音
    public static final Supplier<SoundEvent> ENTROPY_ICICLE_SHOOT = registerSoundEvent("entropy_icicle_shoot");
    // 注册“熵冰锥命中”声音
    public static final Supplier<SoundEvent> ENTROPY_ICICLE_HIT = registerSoundEvent("entropy_icicle_hit");
    
    // 注册声音事件方法
    private static Supplier<SoundEvent> registerSoundEvent(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
