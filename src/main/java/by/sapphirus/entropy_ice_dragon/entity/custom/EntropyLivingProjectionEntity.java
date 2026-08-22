package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAreaService.EntropyBand;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * A no-save visual carrier for living-model projections. Exile projections follow their frozen
 * target, while acceleration projections keep the world position captured at creation time.
 */
public final class EntropyLivingProjectionEntity extends Display.ItemDisplay {
  public static final int ACCELERATION_LIFETIME_TICKS = 26;

  private static final int MODE_EXILE = 0;
  private static final int MODE_ACCELERATION = 1;
  private static final EntityDataAccessor<Optional<UUID>> DATA_TARGET_UUID =
      SynchedEntityData.defineId(
          EntropyLivingProjectionEntity.class, EntityDataSerializers.OPTIONAL_UUID);
  private static final EntityDataAccessor<Integer> DATA_TARGET_ID =
      SynchedEntityData.defineId(EntropyLivingProjectionEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> DATA_MODE =
      SynchedEntityData.defineId(EntropyLivingProjectionEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> DATA_INDEX =
      SynchedEntityData.defineId(EntropyLivingProjectionEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> DATA_ENTROPY_BAND =
      SynchedEntityData.defineId(EntropyLivingProjectionEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Float> DATA_FORWARD_OFFSET =
      SynchedEntityData.defineId(EntropyLivingProjectionEntity.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Float> DATA_SIDE_OFFSET =
      SynchedEntityData.defineId(EntropyLivingProjectionEntity.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Float> DATA_VERTICAL_OFFSET =
      SynchedEntityData.defineId(EntropyLivingProjectionEntity.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Float> DATA_CAPTURED_YAW =
      SynchedEntityData.defineId(EntropyLivingProjectionEntity.class, EntityDataSerializers.FLOAT);

  public EntropyLivingProjectionEntity(EntityType<?> entityType, Level level) {
    super(entityType, level);
    this.setNoGravity(true);
    this.noPhysics = true;
    this.noCulling = true;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
    super.defineSynchedData(builder);
    builder.define(DATA_TARGET_UUID, Optional.empty());
    builder.define(DATA_TARGET_ID, -1);
    builder.define(DATA_MODE, MODE_EXILE);
    builder.define(DATA_INDEX, 1);
    builder.define(DATA_ENTROPY_BAND, EntropyBand.NORMAL.ordinal());
    builder.define(DATA_FORWARD_OFFSET, 0.0F);
    builder.define(DATA_SIDE_OFFSET, 0.0F);
    builder.define(DATA_VERTICAL_OFFSET, 0.0F);
    builder.define(DATA_CAPTURED_YAW, 0.0F);
  }

  public void configureExile(
      LivingEntity target,
      int index,
      double forwardOffset,
      double sideOffset,
      double verticalOffset) {
    if (this.level().isClientSide) {
      return;
    }
    setTarget(target);
    this.entityData.set(DATA_MODE, MODE_EXILE);
    this.entityData.set(DATA_INDEX, Math.clamp(index, 0, 2));
    this.entityData.set(DATA_FORWARD_OFFSET, (float) forwardOffset);
    this.entityData.set(DATA_SIDE_OFFSET, (float) sideOffset);
    this.entityData.set(DATA_VERTICAL_OFFSET, (float) verticalOffset);
    updateExilePosition(target);
  }

  public void configureAcceleration(
      LivingEntity target, EntropyBand entropyBand, Vec3 fixedPosition, float capturedYaw) {
    if (this.level().isClientSide) {
      return;
    }
    setTarget(target);
    this.entityData.set(DATA_MODE, MODE_ACCELERATION);
    this.entityData.set(DATA_ENTROPY_BAND, entropyBand.ordinal());
    this.entityData.set(DATA_CAPTURED_YAW, capturedYaw);
    this.setPos(fixedPosition.x, fixedPosition.y, fixedPosition.z);
    this.setYRot(capturedYaw);
    this.setOldPosAndRot();
  }

  @Override
  public void tick() {
    super.tick();
    this.setNoGravity(true);
    this.setDeltaMovement(Vec3.ZERO);
    if (this.level().isClientSide) {
      return;
    }

    if (isExileProjection()) {
      tickExileProjection();
    } else if (this.tickCount >= ACCELERATION_LIFETIME_TICKS) {
      this.discard();
    }
  }

  @Override
  public boolean shouldBeSaved() {
    return false;
  }

  public int targetEntityId() {
    return this.entityData.get(DATA_TARGET_ID);
  }

  public boolean isExileProjection() {
    return this.entityData.get(DATA_MODE) == MODE_EXILE;
  }

  public boolean isExileProjectionFor(UUID targetUuid) {
    return isExileProjection()
        && this.entityData.get(DATA_TARGET_UUID).filter(targetUuid::equals).isPresent();
  }

  public int projectionIndex() {
    return Math.clamp(this.entityData.get(DATA_INDEX), 0, 2);
  }

  public EntropyBand entropyBand() {
    int ordinal =
        Math.clamp(this.entityData.get(DATA_ENTROPY_BAND), 0, EntropyBand.values().length - 1);
    return EntropyBand.values()[ordinal];
  }

  public float capturedYaw() {
    return this.entityData.get(DATA_CAPTURED_YAW);
  }

  public double exileForwardOffset() {
    return this.entityData.get(DATA_FORWARD_OFFSET);
  }

  public double exileSideOffset() {
    return this.entityData.get(DATA_SIDE_OFFSET);
  }

  public double exileVerticalOffset() {
    return this.entityData.get(DATA_VERTICAL_OFFSET);
  }

  private void setTarget(LivingEntity target) {
    this.entityData.set(DATA_TARGET_UUID, Optional.of(target.getUUID()));
    this.entityData.set(DATA_TARGET_ID, target.getId());
  }

  private void tickExileProjection() {
    if (!(this.level() instanceof ServerLevel level)
        || this.entityData.get(DATA_TARGET_UUID).isEmpty()) {
      this.discard();
      return;
    }

    Entity targetEntity = level.getEntity(this.entityData.get(DATA_TARGET_UUID).orElseThrow());
    if (!(targetEntity instanceof LivingEntity target)
        || !target.isAlive()
        || target.isRemoved()
        || !target.hasEffect(EIDEffects.EXILE_EFFECT)) {
      this.discard();
      return;
    }

    this.entityData.set(DATA_TARGET_ID, target.getId());
    updateExilePosition(target);
  }

  private void updateExilePosition(LivingEntity target) {
    float yaw = target.yBodyRot;
    double yawRadians = Math.toRadians(yaw);
    Vec3 forward = new Vec3(-Math.sin(yawRadians), 0.0, Math.cos(yawRadians));
    Vec3 right = new Vec3(forward.z, 0.0, -forward.x);
    double sign = projectionIndex() - 1.0;
    Vec3 position =
        target
            .position()
            .add(forward.scale(sign * exileForwardOffset()))
            .add(right.scale(sign * exileSideOffset()))
            .add(0.0, sign * exileVerticalOffset(), 0.0);
    this.setPos(position.x, position.y, position.z);
    this.setYRot(yaw);
  }
}
