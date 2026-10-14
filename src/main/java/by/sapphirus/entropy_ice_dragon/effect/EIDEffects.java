package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class EIDEffects {
  // 添加效果延迟注册器

  // MOB_EFFECTS - 状态效果的延迟注册器
  // 使用DeferredRegister机制延迟注册，避免过早初始化
  // BuiltInRegistries.MOB_EFFECT: Minecraft原版的状态效果注册表
  // TutorialMod.MOD_ID: 使用模组ID确保注册到正确的命名空间
  public static final DeferredRegister<MobEffect> MOB_EFFECTS =
      DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, Entropy_ice_dragon.MODID);

  // 注册“时停”效果

  // TIMESTOP_EFFECT - "时停"状态效果的注册项
  // Holder: 包装注册结果，提供对注册对象的引用
  public static final Holder<MobEffect> TIME_STOP_EFFECT =
      MOB_EFFECTS.register(
          "time_stop",
          // 使用lambda表达式提供MobEffect的构造逻辑（延迟执行）
          () ->
              new TimeStopEffect( // 创建自定义的TimeStopEffect实例
                  MobEffectCategory.HARMFUL, // 效果分类：（中性/正面/负面）
                  0x6495ED // 效果颜色：RGB颜色值
                  ));

  // 注册“时缓”效果

  // TIMESLOW_EFFECT - "时缓"状态效果的注册项
  // Holder: 包装注册结果，提供对注册对象的引用
  public static final Holder<MobEffect> TIME_SLOW_EFFECT =
      MOB_EFFECTS.register(
          "time_slow",
          // 使用lambda表达式提供MobEffect的构造逻辑（延迟执行）
          () ->
              new TimeSlowEffect( // 创建自定义的TimeSlowEffect实例
                  MobEffectCategory.HARMFUL, // 效果分类：（中性/正面/负面）
                  0x6495ED // 效果颜色：RGB颜色值
                  ));

  public static final Holder<MobEffect> TIME_ACCELERATION_EFFECT =
      MOB_EFFECTS.register(
          "time_acceleration",
          () -> new TimeAccelerationEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));

  // 注册“熵冰鳞”效果，用于回溯

  // EntropyIceScale_EFFECT - "熵冰鳞"状态效果的注册项
  // Holder: 包装注册结果，提供对注册对象的引用
  public static final Holder<MobEffect> ENTROPY_ICE_SCALE_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice_scale",
          // 使用lambda表达式提供MobEffect的构造逻辑（延迟执行）
          () ->
              new EntropyIceScaleEffect( // 创建自定义的EntropyIceScaleEffect实例
                  MobEffectCategory.BENEFICIAL, // 效果分类：（中性/正面/负面）
                  0x6495ED // 效果颜色：RGB颜色值
                  ));
  public static final Holder<MobEffect> ENTROPY_REVERSE_SCALE_CAST_EFFECT =
      MOB_EFFECTS.register(
          "entropy_reverse_scale_cast",
          () -> new EntropyReverseScaleCastEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“放逐”效果
  public static final Holder<MobEffect> EXILE_EFFECT =
      MOB_EFFECTS.register("exile", () -> new ExileEffect(MobEffectCategory.HARMFUL, 0x6495ED));
  public static final Holder<MobEffect> ENTROPY_EXILE_BREATH_CONTROL_EFFECT =
      MOB_EFFECTS.register(
          "entropy_exile_breath_control",
          () -> new EntropyExileBreathControlEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“熵冰”效果
  public static final Holder<MobEffect> ENTROPY_ICE_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice", () -> new EntropyIceEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“熵冰之力”常驻标记效果
  public static final Holder<MobEffect> ENTROPY_ICE_POWER_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice_power",
          () -> new EntropyIcePowerEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“熵衡之律”常驻标记与高熵魔力恢复协调效果
  public static final Holder<MobEffect> ENTROPY_BALANCE_LAW_EFFECT =
      MOB_EFFECTS.register(
          "entropy_balance_law",
          () -> new EntropyBalanceLawEffect(MobEffectCategory.NEUTRAL, 0x6495ED));
  // 注册“熵变”效果
  public static final Holder<MobEffect> ENTROPY_CHANGE_EFFECT =
      MOB_EFFECTS.register(
          "entropy_change", () -> new EntropyChangeEffect(MobEffectCategory.NEUTRAL, 0x6495ED));
  // 注册“缺陷”效果
  public static final Holder<MobEffect> PENALTY_EFFECT =
      MOB_EFFECTS.register("penalty", () -> new PenaltyEffect(MobEffectCategory.HARMFUL, 0x6495ED));
  public static final Holder<MobEffect> CORE_STABILITY_EFFECT =
      MOB_EFFECTS.register(
          "core_stability", () -> new FoodProtectionEffect(MobEffectCategory.BENEFICIAL, 0x7FE8FF));
  public static final Holder<MobEffect> CORE_STRAIN_EFFECT =
      MOB_EFFECTS.register(
          "core_strain", () -> new EntropyCoreStrainEffect(MobEffectCategory.HARMFUL, 0x8158CF));
  public static final Holder<MobEffect> ORDER_ECHO_EFFECT =
      MOB_EFFECTS.register(
          "order_echo", () -> new FoodProtectionEffect(MobEffectCategory.BENEFICIAL, 0xA5ECFF));
  public static final Holder<MobEffect> CHAOS_PULSE_EFFECT =
      MOB_EFFECTS.register(
          "chaos_pulse", () -> new FoodProtectionEffect(MobEffectCategory.BENEFICIAL, 0xA970E8));
  public static final Holder<MobEffect> RESIDUAL_SHELL_EFFECT =
      MOB_EFFECTS.register(
          "residual_shell", () -> new FoodProtectionEffect(MobEffectCategory.BENEFICIAL, 0xD4F4FF));
  public static final Holder<MobEffect> THERMAL_SEAL_EFFECT =
      MOB_EFFECTS.register(
          "thermal_seal", () -> new FoodProtectionEffect(MobEffectCategory.BENEFICIAL, 0xA9F4FF));
  // 注册“熵冰化身”效果
  public static final Holder<MobEffect> ENTROPY_ICE_AVATAR_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice_avatar",
          () -> new EntropyIceAvatarEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  public static final Holder<MobEffect> ENTROPY_ICE_AVATAR_CAST_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice_avatar_cast",
          () -> new EntropyIceAvatarCastEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“时间线”效果
  public static final Holder<MobEffect> TIMELINE_EFFECT =
      MOB_EFFECTS.register(
          "timeline", () -> new TimelineEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  public static final Holder<MobEffect> ENTROPY_ICE_TIMELINE_CAST_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice_timeline_cast",
          () -> new EntropyIceTimelineCastEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“熵冰风暴”效果
  public static final Holder<MobEffect> ENTROPY_ICE_STORM_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice_storm",
          () -> new EntropyIceStormEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  public static final Holder<MobEffect> ENTROPY_RIFT_LEAP_CAST_EFFECT =
      MOB_EFFECTS.register(
          "entropy_rift_leap_cast",
          () -> new EntropyRiftLeapCastEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“熵冰领域”施法触发与两种长期控制效果
  public static final Holder<MobEffect> ENTROPY_ICE_AREA_CAST_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice_area_cast",
          () -> new EntropyIceAreaCastEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  public static final Holder<MobEffect> ENTROPY_REDUCTION_AREA_EFFECT =
      MOB_EFFECTS.register(
          "entropy_reduction_area",
          () -> new EntropyReductionAreaEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  public static final Holder<MobEffect> ENTROPY_INCREASE_AREA_EFFECT =
      MOB_EFFECTS.register(
          "entropy_increase_area",
          () -> new EntropyIncreaseAreaEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“熵冰凝聚”效果
  public static final Holder<MobEffect> ENTROPY_ICE_CONDENSATION_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice_condensation",
          () -> new EntropyIceCondensationEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“熵序冰弹”效果，用于发射熵冰弹
  public static final Holder<MobEffect> ENTROPY_ORDER_MISSILE_EFFECT =
      MOB_EFFECTS.register(
          "entropy_order_missile",
          () -> new EntropyOrderMissileEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“熵冰回魂”效果，免死被动
  public static final Holder<MobEffect> ENTROPY_ICE_REVIVAL_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice_revival",
          () -> new EntropyIceRevivalEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“熵冰坚韧”效果
  public static final Holder<MobEffect> ENTROPY_ICE_TENACITY_EFFECT =
      MOB_EFFECTS.register(
          "entropy_ice_tenacity",
          () -> new EntropyIceTenacityEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  public static final Holder<MobEffect> MAGIC_RESISTANCE_EFFECT =
      MOB_EFFECTS.register(
          "magic_resistance",
          () -> new MagicResistanceEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“低熵抗性”常驻标记效果
  public static final Holder<MobEffect> LOW_ENTROPY_RESISTANCE_EFFECT =
      MOB_EFFECTS.register(
          "low_entropy_resistance",
          () -> new LowEntropyResistanceEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));
  // 注册“熵乱”效果
  public static final Holder<MobEffect> ENTROPY_CHAOS_EFFECT =
      MOB_EFFECTS.register(
          "entropy_chaos", () -> new EntropyChaosEffect(MobEffectCategory.HARMFUL, 0x6495ED));
  // 注册“熵时”效果，这个效果是玩家使用“熵乱冰息”的附加效果，用于改变方块实体的时间
  public static final Holder<MobEffect> ENTROPY_TIME_EFFECT =
      MOB_EFFECTS.register(
          "entropy_time", () -> new EntropyTimeEffect(MobEffectCategory.BENEFICIAL, 0x6495ED));

  // 注册事件线路
  public static void register(IEventBus eventBus) {
    MOB_EFFECTS.register(eventBus);
  }
}
