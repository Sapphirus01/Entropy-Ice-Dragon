package by.sapphirus.entropy_ice_dragon.entity;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.*;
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
                  .clientTrackingRange(8)
                  .updateInterval(1)
                  .build("entropy_icicle"));

  // 注册随机绕转熵冰锥展示实体类
  public static final Supplier<EntityType<OrbitingEntropyIcicleItemDisplayEntity>>
      ORBITING_ENTROPY_ICICLE_ITEM_DISPLAY =
          ENTITY_TYPES.register(
              "orbiting_entropy_icicle_item_display",
              () ->
                  EntityType.Builder.<OrbitingEntropyIcicleItemDisplayEntity>of(
                          OrbitingEntropyIcicleItemDisplayEntity::new, MobCategory.MISC)
                      .sized(0.5f, 1.15f)
                      .clientTrackingRange(64)
                      .updateInterval(1)
                      .build("orbiting_entropy_icicle_item_display"));

  // 注册随机绕转熵冰鳞展示实体类
  public static final Supplier<EntityType<OrbitingEntropyIceScaleItemDisplayEntity>>
      ORBITING_ENTROPY_ICE_SCALE_ITEM_DISPLAY =
          ENTITY_TYPES.register(
              "orbiting_entropy_ice_scale_item_display",
              () ->
                  EntityType.Builder.<OrbitingEntropyIceScaleItemDisplayEntity>of(
                          OrbitingEntropyIceScaleItemDisplayEntity::new, MobCategory.MISC)
                      .sized(0.25f, 0.5f)
                      .clientTrackingRange(64)
                      .updateInterval(1)
                      .build("orbiting_entropy_ice_scale_item_display"));

  // 注册熵冰飞弹弹射物实体类
  public static final Supplier<EntityType<EntropyOrderMissileEntity>> ENTROPY_ORDER_MISSILE =
      ENTITY_TYPES.register(
          "entropy_order_missile",
          () ->
              EntityType.Builder.<EntropyOrderMissileEntity>of(
                      EntropyOrderMissileEntity::new, MobCategory.MISC)
                  .sized(0.5f, 1.15f)
                  .updateInterval(1)
                  .build("entropy_order_missile"));

  // 注册绕转熵冰飞弹展示实体类
  public static final Supplier<EntityType<OrbitingEntropyOrderMissileItemDisplayEntity>>
      ORBITING_ENTROPY_ORDER_MISSILE_ITEM_DISPLAY =
          ENTITY_TYPES.register(
              "orbiting_entropy_order_missile_item_display",
              () ->
                  EntityType.Builder.<OrbitingEntropyOrderMissileItemDisplayEntity>of(
                          OrbitingEntropyOrderMissileItemDisplayEntity::new, MobCategory.MISC)
                      .sized(0.25f, 0.5f)
                      .clientTrackingRange(64)
                      .updateInterval(1)
                      .build("orbiting_entropy_order_missile_item_display"));

  // 注册随机绕转镜影展示实体类
  public static final Supplier<EntityType<OrbitingMirrorImageItemDisplayEntity>>
      ORBITING_MIRROR_IMAGE_ITEM_DISPLAY =
          ENTITY_TYPES.register(
              "orbiting_mirror_image_item_display",
              () ->
                  EntityType.Builder.<OrbitingMirrorImageItemDisplayEntity>of(
                          OrbitingMirrorImageItemDisplayEntity::new, MobCategory.MISC)
                      .noSave()
                      .sized(0.25f, 0.5f)
                      .clientTrackingRange(64)
                      .updateInterval(1)
                      .build("orbiting_mirror_image_item_display"));

  public static final Supplier<EntityType<EntropyAreaDragonProjectionEntity>>
      ENTROPY_AREA_DRAGON_PROJECTION =
          ENTITY_TYPES.register(
              "entropy_area_dragon_projection",
              () ->
                  EntityType.Builder.<EntropyAreaDragonProjectionEntity>of(
                          EntropyAreaDragonProjectionEntity::new, MobCategory.MISC)
                      .noSave()
                      .sized(0.05F, 0.05F)
                      .clientTrackingRange(64)
                      .updateInterval(1)
                      .build("entropy_area_dragon_projection"));

  public static final Supplier<EntityType<EntropyLivingProjectionEntity>>
      ENTROPY_LIVING_PROJECTION =
          ENTITY_TYPES.register(
              "entropy_living_projection",
              () ->
                  EntityType.Builder.<EntropyLivingProjectionEntity>of(
                          EntropyLivingProjectionEntity::new, MobCategory.MISC)
                      .noSave()
                      .sized(0.05F, 0.05F)
                      .clientTrackingRange(64)
                      .updateInterval(1)
                      .build("entropy_living_projection"));

  public static void register(IEventBus eventBus) {
    ENTITY_TYPES.register(eventBus);
  }
}
