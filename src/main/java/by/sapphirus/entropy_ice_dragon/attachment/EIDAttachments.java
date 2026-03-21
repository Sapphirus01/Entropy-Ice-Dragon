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
  public static final Supplier<AttachmentType<Float>> EID_STORAGE_HEALTH =
      ATTACHMENT_TYPES.register(
          "eid_storage_health",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 存储伤害吸收
  public static final Supplier<AttachmentType<Float>> EID_STORAGE_ABSORPTION =
      ATTACHMENT_TYPES.register(
          "eid_storage_absorption",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 存储饥饿值
  public static final Supplier<AttachmentType<Integer>> EID_STORAGE_FOODLEVEL =
      ATTACHMENT_TYPES.register(
          "eid_storage_foodlevel",
          () ->
              AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

  // 存储饱和度
  public static final Supplier<AttachmentType<Float>> EID_STORAGE_SATURATION =
      ATTACHMENT_TYPES.register(
          "eid_storage_saturation",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 存储熵
  public static final Supplier<AttachmentType<Double>> EID_STORAGE_ENTROPY =
      ATTACHMENT_TYPES.register(
          "eid_storage_entropy",
          () ->
              AttachmentType.builder(() -> 0.0)
                  .serialize(Codec.DOUBLE)
                  .sync(ByteBufCodecs.DOUBLE)
                  .build());

  // 存储效果实例列表
  public static final Supplier<AttachmentType<List<MobEffectInstance>>> EID_STORAGE_MOBEFFECTINSTANCES =
      ATTACHMENT_TYPES.register(
          "eid_storage_mobeffectinstances",
          () ->
              AttachmentType.<List<MobEffectInstance>>builder(() -> new ArrayList<>())
                  .serialize(Codec.list(MobEffectInstance.CODEC))
                  .build());

  // 熵冰化身
  // 存储等级
  public static final Supplier<AttachmentType<Integer>> EID_STORAGE_LEVEL =
      ATTACHMENT_TYPES.register(
          "eid_storage_level",
          () ->
              AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

  // 存储伤害
  public static final Supplier<AttachmentType<Float>> EID_STORAGE_DAMAGE =
      ATTACHMENT_TYPES.register(
          "eid_storage_damage",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 造成伤害判定器
  public static final Supplier<AttachmentType<Boolean>> EID_ONHURT =
      ATTACHMENT_TYPES.register(
          "eid_onhurt",
          () ->
              AttachmentType.builder(() -> false)
                  .serialize(Codec.BOOL)
                  .sync(ByteBufCodecs.BOOL)
                  .build());

  // 熵冰时线
  // 熵冰等级
  public static final Supplier<AttachmentType<Integer>> EID_ENTROPYICE_LEVEL =
      ATTACHMENT_TYPES.register(
          "eid_entropyice_level",
          () ->
              AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

    // 熵冰风暴
    // 攻击判定器
    public static final Supplier<AttachmentType<Boolean>> EID_ONATTACK =
            ATTACHMENT_TYPES.register(
                    "eid_onattack",
                    () ->
                            AttachmentType.builder(() -> false)
                                    .serialize(Codec.BOOL)
                                    .sync(ByteBufCodecs.BOOL)
                                    .build());

    // 计数器
    public static final Supplier<AttachmentType<Integer>> EID_ENTROPYICE_COUNT =
            ATTACHMENT_TYPES.register(
                    "eid_entropyice_count",
                    () ->
                            AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

    // 熵冰领域
    // 位置储存
    public static final Supplier<AttachmentType<Vec3>> EID_POS =
            ATTACHMENT_TYPES.register(
                    "eid_pos",
                    () ->
                            AttachmentType.<Vec3>builder(() -> null)
                                    .serialize((Vec3.CODEC))
                                    .build());


  // 注册事件线路
  public static void register(IEventBus eventBus) {
    ATTACHMENT_TYPES.register(eventBus);
  }
}
