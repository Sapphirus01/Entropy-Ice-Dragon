package by.sapphirus.entropy_ice_dragon.attachment;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.effect.MobEffectInstance;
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
  public static final Supplier<AttachmentType<Float>> STORAGE_HEALTH =
      ATTACHMENT_TYPES.register(
          "storage_health",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 存储伤害吸收
  public static final Supplier<AttachmentType<Float>> STORAGE_ABSORPTION =
      ATTACHMENT_TYPES.register(
          "storage_absorption",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 存储饥饿值
  public static final Supplier<AttachmentType<Integer>> STORAGE_FOODLEVEL =
      ATTACHMENT_TYPES.register(
          "storage_foodlevel",
          () ->
              AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

  // 存储饱和度
  public static final Supplier<AttachmentType<Float>> STORAGE_SATURATION =
      ATTACHMENT_TYPES.register(
          "storage_saturation",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 存储熵
  public static final Supplier<AttachmentType<Double>> STORAGE_ENTROPY =
      ATTACHMENT_TYPES.register(
          "storage_entropy",
          () ->
              AttachmentType.builder(() -> 0.0)
                  .serialize(Codec.DOUBLE)
                  .sync(ByteBufCodecs.DOUBLE)
                  .build());

  // 存储效果实例列表
  public static final Supplier<AttachmentType<List<MobEffectInstance>>> STORAGE_MOBEFFECTINSTANCES =
      ATTACHMENT_TYPES.register(
          "storage_mobeffectinstances",
          () ->
              AttachmentType.<List<MobEffectInstance>>builder(() -> new ArrayList<>())
                  .serialize(Codec.list(MobEffectInstance.CODEC))
                  .build());

  // 熵冰化身
  // 存储等级
  public static final Supplier<AttachmentType<Integer>> STORAGE_LEVEL =
      ATTACHMENT_TYPES.register(
          "storage_level",
          () ->
              AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

  // 存储伤害
  public static final Supplier<AttachmentType<Float>> STORAGE_DAMAGE =
      ATTACHMENT_TYPES.register(
          "storage_damage",
          () ->
              AttachmentType.builder(() -> 0f)
                  .serialize(Codec.FLOAT)
                  .sync(ByteBufCodecs.FLOAT)
                  .build());

  // 造成伤害判定器
  public static final Supplier<AttachmentType<Boolean>> ONHURT =
      ATTACHMENT_TYPES.register(
          "onhurt",
          () ->
              AttachmentType.builder(() -> false)
                  .serialize(Codec.BOOL)
                  .sync(ByteBufCodecs.BOOL)
                  .build());

  // 熵冰时线
  // 熵冰等级
  public static final Supplier<AttachmentType<Integer>> ENTROPYICE_LEVEL =
      ATTACHMENT_TYPES.register(
          "entropyice_level",
          () ->
              AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());

  // 注册事件线路
  public static void register(IEventBus eventBus) {
    ATTACHMENT_TYPES.register(eventBus);
  }
}
