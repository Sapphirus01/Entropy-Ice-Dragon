package by.sapphirus.entropy_ice_dragon.sound;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class EIDSounds {
  public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
      DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Entropy_ice_dragon.MODID);

  // 注册“熵冰锥生成”声音
  public static final Supplier<SoundEvent> ENTROPY_ICICLE_GENERATION =
      registerSoundEvent("entropy_icicle_generation");
  // 注册“熵冰锥发射”声音
  public static final Supplier<SoundEvent> ENTROPY_ICICLE_SHOOT =
      registerSoundEvent("entropy_icicle_shoot");
  // 注册“熵冰锥命中”声音
  public static final Supplier<SoundEvent> ENTROPY_ICICLE_HIT =
      registerSoundEvent("entropy_icicle_hit");
  public static final Supplier<SoundEvent> ENTROPY_ORDER_MISSILE_LAUNCH =
      registerSoundEvent("entropy_order_missile_launch");
  public static final Supplier<SoundEvent> ENTROPY_ORDER_MISSILE_IMPACT =
      registerSoundEvent("entropy_order_missile_impact");
  public static final Supplier<SoundEvent> TIMELINE_FREEZE = registerSoundEvent("timeline_freeze");
  public static final Supplier<SoundEvent> TIMELINE_SHATTER =
      registerSoundEvent("timeline_shatter");
  public static final Supplier<SoundEvent> RIFT_OPEN = registerSoundEvent("rift_open");
  public static final Supplier<SoundEvent> RIFT_CLOSE = registerSoundEvent("rift_close");
  public static final Supplier<SoundEvent> ENTROPY_ICE_AREA_EXPAND =
      registerSoundEvent("entropy_ice_area_expand");
  public static final Supplier<SoundEvent> ENTROPY_CRYSTAL_FORM =
      registerSoundEvent("entropy_crystal_form");
  public static final Supplier<SoundEvent> ENTROPY_ICE_AVATAR_SHELL =
      registerSoundEvent("entropy_ice_avatar_shell");
  public static final Supplier<SoundEvent> ENTROPY_ICE_AVATAR_SETTLE =
      registerSoundEvent("entropy_ice_avatar_settle");
  public static final Supplier<SoundEvent> ENTROPY_REVERSE_SCALE_RECORD =
      registerSoundEvent("entropy_reverse_scale_record");
  public static final Supplier<SoundEvent> ENTROPY_REVERSE_SCALE_RESTORE =
      registerSoundEvent("entropy_reverse_scale_restore");
  public static final Supplier<SoundEvent> ENTROPY_CHAOS_BREATH_START =
      registerSoundEvent("entropy_chaos_breath_start");
  public static final Supplier<SoundEvent> ENTROPY_EXILE_BREATH_START =
      registerSoundEvent("entropy_exile_breath_start");
  public static final Supplier<SoundEvent> ENTROPY_ICE_STORM_START =
      registerSoundEvent("entropy_ice_storm_start");
  public static final Supplier<SoundEvent> ENTROPY_STATE_SHIFT =
      registerSoundEvent("entropy_state_shift");

  // 注册声音事件方法
  private static Supplier<SoundEvent> registerSoundEvent(String name) {
    ResourceLocation id = Entropy_ice_dragon.addonId(name);
    return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
  }

  public static void register(IEventBus eventBus) {
    SOUND_EVENTS.register(eventBus);
  }
}
