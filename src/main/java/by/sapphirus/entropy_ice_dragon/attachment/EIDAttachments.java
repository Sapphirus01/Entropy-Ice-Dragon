package by.sapphirus.entropy_ice_dragon.attachment;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class EIDAttachments {
  // 添加自定义附件注册器
  public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
      DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Entropy_ice_dragon.MODID);

  // 熵
  public static final Supplier<AttachmentType<Double>> ENTROPY =
      ATTACHMENT_TYPES.register(
          "entropy",
          () ->
              AttachmentType.builder(() -> 0.0)
                  .serialize(Codec.DOUBLE)
                  .sync(ByteBufCodecs.DOUBLE)
                  .build());

  // 熵逆冰鳞
  // 存储血量
  public static final Supplier<AttachmentType<Float>> ENTROPY_ICE_SCALE_HEALTH =
      ATTACHMENT_TYPES.register(
          "entropy_ice_scale_health",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 存储伤害吸收
  public static final Supplier<AttachmentType<Float>> ENTROPY_ICE_SCALE_ABSORPTION =
      ATTACHMENT_TYPES.register(
          "entropy_ice_scale_absorption",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 存储饥饿值
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_SCALE_FOODLEVEL =
      ATTACHMENT_TYPES.register(
          "entropy_ice_scale_foodlevel",
          () ->
              AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

  // 存储饱和度
  public static final Supplier<AttachmentType<Float>> ENTROPY_ICE_SCALE_SATURATION =
      ATTACHMENT_TYPES.register(
          "entropy_ice_scale_saturation",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 存储熵
  public static final Supplier<AttachmentType<Double>> ENTROPY_ICE_SCALE_ENTROPY =
      ATTACHMENT_TYPES.register(
          "entropy_ice_scale_entropy",
          () ->
              AttachmentType.builder(() -> 0.0)
                  .serialize(Codec.DOUBLE)
                  .sync(ByteBufCodecs.DOUBLE)
                  .build());

  // 存储效果实例列表
  public static final Supplier<AttachmentType<List<MobEffectInstance>>>
      ENTROPY_ICE_SCALE_MOBEFFECTINSTANCES =
          ATTACHMENT_TYPES.register(
              "entropy_ice_scale_mobeffectinstances",
              () ->
                  AttachmentType.<List<MobEffectInstance>>builder(() -> new ArrayList<>())
                      .serialize(Codec.list(MobEffectInstance.CODEC))
                      .build());

  // 熵冰化身
  // 存储熵冰等级
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_AVATAR_ENTROPY_ICE_AMPLIFIER =
      ATTACHMENT_TYPES.register(
          "entropy_ice_avatar_entropy_ice_amplifier",
          () ->
              AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

  // 存储伤害
  public static final Supplier<AttachmentType<Float>> ENTROPY_ICE_AVATAR_DAMAGE =
      ATTACHMENT_TYPES.register(
          "entropy_ice_avatar_damage",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 造成伤害判定器
  public static final Supplier<AttachmentType<Boolean>> ENTROPY_ICE_AVATAR_ONHURT =
      ATTACHMENT_TYPES.register(
          "entropy_ice_avatar_onhurt",
          () ->
              AttachmentType.builder(() -> false)
                  .serialize(Codec.BOOL)
                  .sync(ByteBufCodecs.BOOL)
                  .build());

  // 熵冰时线
  // 熵冰等级
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER =
      ATTACHMENT_TYPES.register(
          "entropy_ice_timeline_entropy_ice_amplifier",
          () ->
              AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

  // 熵冰风暴
  // 攻击判定器
  public static final Supplier<AttachmentType<Boolean>> ENTROPY_ICE_STORM_ONATTACK =
      ATTACHMENT_TYPES.register(
          "entropy_ice_storm_onattack",
          () ->
              AttachmentType.builder(() -> false)
                  .serialize(Codec.BOOL)
                  .sync(ByteBufCodecs.BOOL)
                  .build());

  // 计数器
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT =
      ATTACHMENT_TYPES.register(
          "entropy_ice_storm_entropy_ice_count",
          () ->
              AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

  // 熵冰领域
  // 存储位置
  public static final Supplier<AttachmentType<Vec3>> ENTROPY_ICE_IREA_POS =
      ATTACHMENT_TYPES.register(
          "entropy_ice_irea_pos",
          () -> AttachmentType.<Vec3>builder(() -> null).serialize((Vec3.CODEC)).build());

  // 熵序冰弹
    // 存储等级
    public static final Supplier<AttachmentType<Integer>> ENTROPY_ORDER_MISSILE_AMPLIFIER =
            ATTACHMENT_TYPES.register(
                    "entropy_order_missile_amplifier",
                    () ->
                            AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());
    // 熵冰回魂
    // 计时器   copyOnDeath()方法可以在玩家死亡后保留附件信息
    public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_REVIVAL_TIMER =
            ATTACHMENT_TYPES.register(
                    "entropy_ice_revival_timer",
                    () ->
                            AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).copyOnDeath().build());
    // 自定义复活动画标记（用于 Mixin 判断）
    public static final Supplier<AttachmentType<Boolean>> IS_CUSTOM_REVIVAL =
            ATTACHMENT_TYPES.register(
                    "is_custom_revival",
                    () -> AttachmentType.builder(() -> false)
                            .serialize(Codec.BOOL)
                            .sync(ByteBufCodecs.BOOL)  // 添加这行！确保同步到客户端
                            .build()
            );

    // 注册事件线路
  public static void register(IEventBus eventBus) {
    ATTACHMENT_TYPES.register(eventBus);
  }
}
