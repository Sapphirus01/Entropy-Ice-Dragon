package by.sapphirus.entropy_ice_dragon.attachment;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.compat.NeoForgeAttachmentCompat;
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
  private static final Codec<Double> ENTROPY_CODEC =
      Codec.DOUBLE.xmap(EntropyAttachmentHandler::clamp, EntropyAttachmentHandler::clamp);

  // 添加自定义附件注册器
  public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
      DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Entropy_ice_dragon.MODID);

  // 熵
  public static final Supplier<AttachmentType<Double>> ENTROPY =
      ATTACHMENT_TYPES.register(
          "entropy",
          () ->
              NeoForgeAttachmentCompat.withSync(
                      AttachmentType.builder(() -> 0.0).serialize(ENTROPY_CODEC),
                      ByteBufCodecs.DOUBLE)
                  .build());

  // Owner-only HUD snapshot, supplied by EntropyExperienceSyncPayload on every supported version.
  public static final Supplier<AttachmentType<EntropyExperienceView>> ENTROPY_EXPERIENCE_VIEW =
      ATTACHMENT_TYPES.register(
          "entropy_experience_view",
          () -> AttachmentType.builder(() -> EntropyExperienceView.EMPTY).build());

  // 熵逆冰鳞
  // 存储血量
  public static final Supplier<AttachmentType<Float>> ENTROPY_ICE_SCALE_HEALTH =
      ATTACHMENT_TYPES.register(
          "entropy_ice_scale_health",
          () -> AttachmentType.builder(() -> 0f).serialize(Codec.FLOAT).build());

  // 存储伤害吸收
  public static final Supplier<AttachmentType<Float>> ENTROPY_ICE_SCALE_ABSORPTION =
      ATTACHMENT_TYPES.register(
          "entropy_ice_scale_absorption",
          () -> AttachmentType.builder(() -> 0f).serialize(Codec.FLOAT).build());

  // 存储饥饿值
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_SCALE_FOODLEVEL =
      ATTACHMENT_TYPES.register(
          "entropy_ice_scale_foodlevel",
          () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

  // 存储饱和度
  public static final Supplier<AttachmentType<Float>> ENTROPY_ICE_SCALE_SATURATION =
      ATTACHMENT_TYPES.register(
          "entropy_ice_scale_saturation",
          () -> AttachmentType.builder(() -> 0f).serialize(Codec.FLOAT).build());

  // 存储熵
  public static final Supplier<AttachmentType<Double>> ENTROPY_ICE_SCALE_ENTROPY =
      ATTACHMENT_TYPES.register(
          "entropy_ice_scale_entropy",
          () -> AttachmentType.builder(() -> 0.0).serialize(Codec.DOUBLE).build());

  // 存储效果实例列表
  public static final Supplier<AttachmentType<List<MobEffectInstance>>>
      ENTROPY_ICE_SCALE_MOBEFFECTINSTANCES =
          ATTACHMENT_TYPES.register(
              "entropy_ice_scale_mobeffectinstances",
              () ->
                  AttachmentType.<List<MobEffectInstance>>builder(() -> new ArrayList<>())
                      .serialize(Codec.list(MobEffectInstance.CODEC))
                      .build());

  // Unified atomic snapshot. Persisted server-side, intentionally not synchronized or copied on
  // death. NeoForge still copies serializable attachments for non-death player clones.
  public static final Supplier<AttachmentType<EntropyReverseScaleSnapshot>>
      ENTROPY_REVERSE_SCALE_SNAPSHOT =
          ATTACHMENT_TYPES.register(
              "entropy_reverse_scale_snapshot",
              () ->
                  AttachmentType.builder(() -> EntropyReverseScaleSnapshot.EMPTY)
                      .serialize(
                          EntropyReverseScaleSnapshot.CODEC, EntropyReverseScaleSnapshot::valid)
                      .build());

  // 熵冰化身统一持久状态。它不向客户端同步，也不在普通死亡时复制。
  public static final Supplier<AttachmentType<EntropyIceAvatarState>> ENTROPY_ICE_AVATAR_STATE =
      ATTACHMENT_TYPES.register(
          "entropy_ice_avatar_state",
          () ->
              AttachmentType.builder(() -> EntropyIceAvatarState.EMPTY)
                  .serialize(EntropyIceAvatarState.CODEC, EntropyIceAvatarState::valid)
                  .build());

  // 客户端只需要低/高熵视觉区间；累计伤害、计时和生命周期阶段保持服务端私有。
  public static final Supplier<AttachmentType<Boolean>> ENTROPY_ICE_AVATAR_HIGH_ENTROPY =
      ATTACHMENT_TYPES.register(
          "entropy_ice_avatar_high_entropy",
          () ->
              NeoForgeAttachmentCompat.withSync(
                      AttachmentType.builder(() -> false), ByteBufCodecs.BOOL)
                  .build());

  // 只同步公共粒子所需的能力标记/等级、熵冰层数和熵乱冰息活动标记。
  public static final Supplier<AttachmentType<Integer>> ENTROPY_PASSIVE_VISUAL_STATE =
      ATTACHMENT_TYPES.register(
          "entropy_passive_visual_state",
          () ->
              NeoForgeAttachmentCompat.withSync(
                      AttachmentType.builder(() -> 0), ByteBufCodecs.VAR_INT)
                  .build());

  // 只同步领域模式及其编码配置；客户端据此为所有观察者生成同一组领域粒子。
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_AREA_VISUAL_STATE =
      ATTACHMENT_TYPES.register(
          "entropy_ice_area_visual_state",
          () ->
              NeoForgeAttachmentCompat.withSync(
                      AttachmentType.builder(() -> 0), ByteBufCodecs.VAR_INT)
                  .build());

  // 熵冰时线统一持久状态。玩法状态保持服务端权威；客户端从受追踪展示实体读取视觉数据。
  public static final Supplier<AttachmentType<EntropyIceTimelineState>> ENTROPY_ICE_TIMELINE_STATE =
      ATTACHMENT_TYPES.register(
          "entropy_ice_timeline_state",
          () ->
              AttachmentType.builder(() -> EntropyIceTimelineState.EMPTY)
                  .serialize(EntropyIceTimelineState.CODEC, EntropyIceTimelineState::valid)
                  .build());

  // 0.18.4 及更早版本的兼容注册 ID。新业务只迁移读取，不再写入。
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_AVATAR_ENTROPY_ICE_AMPLIFIER =
      ATTACHMENT_TYPES.register(
          "entropy_ice_avatar_entropy_ice_amplifier",
          () -> AttachmentType.builder(() -> 0).serialize(Codec.INT, value -> false).build());

  public static final Supplier<AttachmentType<Float>> ENTROPY_ICE_AVATAR_DAMAGE =
      ATTACHMENT_TYPES.register(
          "entropy_ice_avatar_damage",
          () -> AttachmentType.builder(() -> 0f).serialize(Codec.FLOAT).build());

  public static final Supplier<AttachmentType<Boolean>> ENTROPY_ICE_AVATAR_ONHURT =
      ATTACHMENT_TYPES.register(
          "entropy_ice_avatar_onhurt",
          () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL, value -> false).build());

  // 0.18.5 熵冰时线兼容注册 ID。新业务只迁移读取，不再写入。
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER =
      ATTACHMENT_TYPES.register(
          "entropy_ice_timeline_entropy_ice_amplifier",
          () -> AttachmentType.builder(() -> 0).serialize(Codec.INT, value -> false).build());

  // 熵冰风暴
  // 攻击判定器
  public static final Supplier<AttachmentType<Boolean>> ENTROPY_ICE_STORM_ONATTACK =
      ATTACHMENT_TYPES.register(
          "entropy_ice_storm_onattack",
          () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL, value -> false).build());

  // 计数器
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT =
      ATTACHMENT_TYPES.register(
          "entropy_ice_storm_entropy_ice_count",
          () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

  // 本轮风暴是否使用施法前 entropy >= 10 的混合模式。仅服务端持久化。
  public static final Supplier<AttachmentType<Boolean>> ENTROPY_ICE_STORM_CHAOS_ENABLED =
      ATTACHMENT_TYPES.register(
          "entropy_ice_storm_chaos_enabled",
          () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).build());

  // 下一次允许成功发射的服务端游戏时间。旧 ONATTACK ID 保留，仅用于迁移读取。
  public static final Supplier<AttachmentType<Long>> ENTROPY_ICE_STORM_NEXT_ATTACK_GAME_TIME =
      ATTACHMENT_TYPES.register(
          "entropy_ice_storm_next_attack_game_time",
          () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).build());

  // 熵冰领域
  // 存储位置
  public static final Supplier<AttachmentType<Vec3>> ENTROPY_ICE_IREA_POS =
      ATTACHMENT_TYPES.register(
          "entropy_ice_irea_pos",
          () -> AttachmentType.<Vec3>builder(() -> null).serialize((Vec3.CODEC)).build());
  // Source-compatible corrected spelling; it intentionally aliases the legacy persisted ID above.
  public static final Supplier<AttachmentType<Vec3>> ENTROPY_ICE_AREA_POS = ENTROPY_ICE_IREA_POS;

  // 熵序冰弹
  // 存储等级
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ORDER_MISSILE_AMPLIFIER =
      ATTACHMENT_TYPES.register(
          "entropy_order_missile_amplifier",
          () -> AttachmentType.builder(() -> 0).serialize(Codec.INT, value -> false).build());
  // 熵冰回魂
  // 计时器   copyOnDeath()方法可以在玩家死亡后保留附件信息
  public static final Supplier<AttachmentType<Integer>> ENTROPY_ICE_REVIVAL_TIMER =
      ATTACHMENT_TYPES.register(
          "entropy_ice_revival_timer",
          () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());
  // 自定义复活动画标记（用于 Mixin 判断）
  public static final Supplier<AttachmentType<Boolean>> ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL =
      ATTACHMENT_TYPES.register(
          "entropy_ice_revival_is_custom_revival",
          () ->
              NeoForgeAttachmentCompat.withSync(
                      AttachmentType.builder(() -> false).serialize(Codec.BOOL, value -> false),
                      ByteBufCodecs.BOOL)
                  .build());

  // 注册事件线路
  public static void register(IEventBus eventBus) {
    ATTACHMENT_TYPES.register(eventBus);
  }
}
