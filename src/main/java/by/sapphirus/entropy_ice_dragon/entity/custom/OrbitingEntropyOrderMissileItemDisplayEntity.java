package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public class OrbitingEntropyOrderMissileItemDisplayEntity extends Display.ItemDisplay {
  private static final String TARGET_OWNER_UUID_TAG = "TargetOwnerUuid";
  private static final String TARGET_PROJECTILE_UUID_TAG = "TargetProjectileUuid";
  private static final String ORBIT_SPEED_TAG = "OrbitSpeed";
  private static final String ORBIT_TIME_TAG = "OrbitTime";
  private static final String AXIS_X_TAG = "AxisX";
  private static final String AXIS_Y_TAG = "AxisY";
  private static final String AXIS_Z_TAG = "AxisZ";
  private static final String OFFSET_X_TAG = "OffsetX";
  private static final String OFFSET_Y_TAG = "OffsetY";
  private static final String OFFSET_Z_TAG = "OffsetZ";
  private static final String SERVER_AGE_TAG = "ServerAge";
  private static final String MISSING_TARGET_TICKS_TAG = "MissingTargetTicks";

  private static final EntityDataAccessor<Optional<UUID>> DATA_TARGET_OWNER_UUID =
      SynchedEntityData.defineId(
          OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.OPTIONAL_UUID);
  private static final EntityDataAccessor<Optional<UUID>> DATA_TARGET_PROJECTILE_UUID =
      SynchedEntityData.defineId(
          OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.OPTIONAL_UUID);
  private static final EntityDataAccessor<Float> DATA_SPEED =
      SynchedEntityData.defineId(
          OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Float> DATA_TIME =
      SynchedEntityData.defineId(
          OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Vector3f> DATA_AXIS =
      SynchedEntityData.defineId(
          OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.VECTOR3);
  private static final EntityDataAccessor<Vector3f> DATA_START_OFFSET =
      SynchedEntityData.defineId(
          OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.VECTOR3);

  private static final int MISSING_TARGET_GRACE_TICKS = 40;
  private static final int MAX_LIFETIME_TICKS = 400;
  private static final double SEARCH_DISTANCE = 160.0;
  private static final double INITIAL_RADIUS = 2.0;
  private static final double FINAL_RADIUS = 0.55;

  private UUID targetOwnerUuid;
  private UUID targetProjectileUuid;
  private Vec3 axis = new Vec3(0.0, 1.0, 0.0);
  private Vec3 startOffset = new Vec3(1.0, 0.0, 0.0);
  private double speed = 0.1;
  private double time = 20.0;
  private int serverAge;
  private int missingTargetTicks;
  private double clientParticleBudget;

  public OrbitingEntropyOrderMissileItemDisplayEntity(EntityType<?> entityType, Level level) {
    super(entityType, level);
    this.setNoGravity(true);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
    super.defineSynchedData(builder);
    builder.define(DATA_TARGET_OWNER_UUID, Optional.empty());
    builder.define(DATA_TARGET_PROJECTILE_UUID, Optional.empty());
    builder.define(DATA_SPEED, 0.1F);
    builder.define(DATA_TIME, 20.0F);
    builder.define(DATA_AXIS, new Vector3f(0.0F, 1.0F, 0.0F));
    builder.define(DATA_START_OFFSET, new Vector3f(1.0F, 0.0F, 0.0F));
  }

  @Override
  public void onAddedToLevel() {
    super.onAddedToLevel();
    if (!this.level().isClientSide && this.targetProjectileUuid != null) {
      OrbitingEntropyOrderMissileItemDisplayManager.getInstance()
          .registerDisplay(this.targetProjectileUuid, this);
    }
  }

  @Override
  public void tick() {
    super.tick();
    this.setNoGravity(true);
    if (this.level().isClientSide) {
      tickClient();
    } else {
      tickServer();
    }
  }

  @Override
  public void addAdditionalSaveData(@NotNull CompoundTag tag) {
    super.addAdditionalSaveData(tag);
    if (this.targetOwnerUuid != null) {
      tag.putUUID(TARGET_OWNER_UUID_TAG, this.targetOwnerUuid);
    }
    if (this.targetProjectileUuid != null) {
      tag.putUUID(TARGET_PROJECTILE_UUID_TAG, this.targetProjectileUuid);
    }
    tag.putDouble(ORBIT_SPEED_TAG, this.speed);
    tag.putDouble(ORBIT_TIME_TAG, Math.max(1.0, this.time));
    tag.putDouble(AXIS_X_TAG, this.axis.x);
    tag.putDouble(AXIS_Y_TAG, this.axis.y);
    tag.putDouble(AXIS_Z_TAG, this.axis.z);
    tag.putDouble(OFFSET_X_TAG, this.startOffset.x);
    tag.putDouble(OFFSET_Y_TAG, this.startOffset.y);
    tag.putDouble(OFFSET_Z_TAG, this.startOffset.z);
    tag.putInt(SERVER_AGE_TAG, Math.max(0, this.serverAge));
    tag.putInt(MISSING_TARGET_TICKS_TAG, Math.max(0, this.missingTargetTicks));
  }

  @Override
  public void readAdditionalSaveData(@NotNull CompoundTag tag) {
    super.readAdditionalSaveData(tag);
    this.targetOwnerUuid =
        tag.hasUUID(TARGET_OWNER_UUID_TAG) ? tag.getUUID(TARGET_OWNER_UUID_TAG) : null;
    this.targetProjectileUuid =
        tag.hasUUID(TARGET_PROJECTILE_UUID_TAG) ? tag.getUUID(TARGET_PROJECTILE_UUID_TAG) : null;
    this.speed = finiteOrDefault(tag.getDouble(ORBIT_SPEED_TAG), 0.1);
    this.time = Math.max(1.0, finiteOrDefault(tag.getDouble(ORBIT_TIME_TAG), 20.0));
    this.axis =
        new Vec3(
            finiteOrDefault(tag.getDouble(AXIS_X_TAG), 0.0),
            finiteOrDefault(tag.getDouble(AXIS_Y_TAG), 1.0),
            finiteOrDefault(tag.getDouble(AXIS_Z_TAG), 0.0));
    this.startOffset =
        new Vec3(
            finiteOrDefault(tag.getDouble(OFFSET_X_TAG), 1.0),
            finiteOrDefault(tag.getDouble(OFFSET_Y_TAG), 0.0),
            finiteOrDefault(tag.getDouble(OFFSET_Z_TAG), 0.0));
    this.serverAge = Math.max(0, tag.getInt(SERVER_AGE_TAG));
    this.missingTargetTicks = Math.max(0, tag.getInt(MISSING_TARGET_TICKS_TAG));
    syncParametersToClient();
  }

  @Override
  public void remove(@NotNull RemovalReason reason) {
    if (!this.level().isClientSide && this.targetProjectileUuid != null) {
      OrbitingEntropyOrderMissileItemDisplayManager.getInstance()
          .unregisterDisplay(this.targetProjectileUuid, this);
    }
    super.remove(reason);
  }

  private void tickClient() {
    UUID projectileUuid = this.entityData.get(DATA_TARGET_PROJECTILE_UUID).orElse(null);
    if (projectileUuid == null) {
      return;
    }

    List<EntropyOrderMissileEntity> projectiles =
        this.level()
            .getEntitiesOfClass(
                EntropyOrderMissileEntity.class,
                this.getBoundingBox().inflate(SEARCH_DISTANCE),
                projectile -> projectile.getUUID().equals(projectileUuid));
    if (projectiles.isEmpty()) {
      return;
    }

    EntropyOrderMissileEntity projectile = projectiles.getFirst();
    double elapsedTicks = projectile.getOrbitElapsedTicks();
    double safeTime = Math.max(1.0F, this.entityData.get(DATA_TIME));
    double radius = orbitRadius(elapsedTicks, safeTime, getTargetOwner());
    double angle = this.entityData.get(DATA_SPEED) * elapsedTicks;

    Vector3f axisVector = this.entityData.get(DATA_AXIS);
    Vector3f offsetVector = this.entityData.get(DATA_START_OFFSET);
    Vec3 syncedAxis =
        normalizeOrDefault(
            new Vec3(axisVector.x, axisVector.y, axisVector.z), new Vec3(0.0, 1.0, 0.0));
    Vec3 syncedOffset =
        normalizeOrDefault(
            new Vec3(offsetVector.x, offsetVector.y, offsetVector.z), new Vec3(1.0, 0.0, 0.0));
    Vec3 center = projectile.position();
    Vec3 direction = rotateAroundAxis(syncedOffset, syncedAxis, angle);
    Vec3 newPos = center.add(direction.scale(radius));

    this.clientParticleBudget += DragonVisualScale.orderFragmentParticlesPerTick(getTargetOwner());
    while (this.clientParticleBudget >= 1.0) {
      this.clientParticleBudget -= 1.0;
      this.level()
          .addParticle(ParticleTypes.DRAGON_BREATH, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
    }

    this.setOldPosAndRot();
    this.setPos(newPos);

    Vec3 tangent = syncedAxis.cross(direction);
    if (this.entityData.get(DATA_SPEED) < 0.0F) {
      tangent = tangent.scale(-1.0);
    }
    if (tangent.lengthSqr() > 1.0E-12) {
      this.lookAt(EntityAnchorArgument.Anchor.FEET, newPos.add(tangent.normalize()));
    }
  }

  private void tickServer() {
    this.serverAge++;
    if (this.serverAge > MAX_LIFETIME_TICKS
        || this.targetOwnerUuid == null
        || this.targetProjectileUuid == null
        || !(this.level() instanceof ServerLevel serverLevel)) {
      this.discard();
      return;
    }

    Entity owner = serverLevel.getEntity(this.targetOwnerUuid);
    Entity projectile = serverLevel.getEntity(this.targetProjectileUuid);
    boolean ownerValid = owner instanceof LivingEntity livingOwner && livingOwner.isAlive();
    if (!ownerValid
        || !(projectile instanceof EntropyOrderMissileEntity orderProjectile)
        || !orderProjectile.isAlive()) {
      this.missingTargetTicks++;
      if (this.missingTargetTicks >= MISSING_TARGET_GRACE_TICKS) {
        this.discard();
      }
      return;
    }

    this.missingTargetTicks = 0;
    double elapsedTicks = orderProjectile.getOrbitElapsedTicks();
    Vector3f axisVector = this.entityData.get(DATA_AXIS);
    Vector3f offsetVector = this.entityData.get(DATA_START_OFFSET);
    Vec3 safeAxis =
        normalizeOrDefault(
            new Vec3(axisVector.x, axisVector.y, axisVector.z), new Vec3(0.0, 1.0, 0.0));
    Vec3 safeOffset =
        normalizeOrDefault(
            new Vec3(offsetVector.x, offsetVector.y, offsetVector.z), new Vec3(1.0, 0.0, 0.0));
    double angle = this.entityData.get(DATA_SPEED) * elapsedTicks;
    double radius = orbitRadius(elapsedTicks, this.entityData.get(DATA_TIME), owner);
    Vec3 direction = rotateAroundAxis(safeOffset, safeAxis, angle);
    // Keep network tracking on the same orbit as client prediction. Sending the projectile center
    // made Display.lerpTo pull the fragment inward before the client pushed it back onto its orbit.
    this.setPos(orderProjectile.position().add(direction.scale(radius)));
  }

  public void setTargetOwner(LivingEntity owner) {
    this.targetOwnerUuid = owner.getUUID();
    if (!this.level().isClientSide) {
      this.entityData.set(DATA_TARGET_OWNER_UUID, Optional.of(this.targetOwnerUuid));
    }
  }

  public Player getTargetOwner() {
    return this.entityData
        .get(DATA_TARGET_OWNER_UUID)
        .map(this.level()::getPlayerByUUID)
        .orElse(null);
  }

  public void setTargetProjectile(UUID uuid) {
    this.targetProjectileUuid = uuid;
    if (!this.level().isClientSide) {
      this.entityData.set(DATA_TARGET_PROJECTILE_UUID, Optional.of(uuid));
    }
  }

  public boolean targetsProjectile(UUID uuid) {
    return uuid != null && uuid.equals(this.targetProjectileUuid);
  }

  public void setDisplayItem(ItemStack itemStack) {
    this.getSlot(0).set(itemStack);
  }

  public void setOrbit(Vec3 axis, double speed, double startAngle, double time) {
    Vec3 safeAxis = normalizeOrDefault(axis, new Vec3(0.0, 1.0, 0.0));
    this.axis = safeAxis;
    if (Math.abs(safeAxis.y) < 0.999) {
      this.startOffset =
          normalizeOrDefault(
              rotateAroundAxis(safeAxis.cross(new Vec3(0.0, 1.0, 0.0)), safeAxis, startAngle),
              new Vec3(1.0, 0.0, 0.0));
    } else {
      this.startOffset =
          normalizeOrDefault(
              rotateAroundAxis(safeAxis.cross(new Vec3(1.0, 0.0, 0.0)), safeAxis, startAngle),
              new Vec3(1.0, 0.0, 0.0));
    }
    this.speed = finiteOrDefault(speed, 0.1);
    this.time = Math.max(1.0, finiteOrDefault(time, 20.0));
    if (!this.level().isClientSide) {
      syncParametersToClient();
    }
  }

  private void syncParametersToClient() {
    if (this.targetOwnerUuid != null) {
      this.entityData.set(DATA_TARGET_OWNER_UUID, Optional.of(this.targetOwnerUuid));
    }
    if (this.targetProjectileUuid != null) {
      this.entityData.set(DATA_TARGET_PROJECTILE_UUID, Optional.of(this.targetProjectileUuid));
    }
    this.entityData.set(DATA_SPEED, (float) this.speed);
    this.entityData.set(DATA_TIME, (float) Math.max(1.0, this.time));
    this.entityData.set(
        DATA_AXIS, new Vector3f((float) this.axis.x, (float) this.axis.y, (float) this.axis.z));
    this.entityData.set(
        DATA_START_OFFSET,
        new Vector3f(
            (float) this.startOffset.x, (float) this.startOffset.y, (float) this.startOffset.z));
  }

  private static Vec3 rotateAroundAxis(Vec3 vector, Vec3 axis, double angle) {
    double cos = Math.cos(angle);
    double sin = Math.sin(angle);
    return vector.scale(cos).add(axis.cross(vector).scale(sin));
  }

  private static double orbitRadius(double elapsedTicks, double orbitTime, Entity owner) {
    double safeTime = Math.max(1.0, finiteOrDefault(orbitTime, 1.0));
    double progress = Math.clamp(finiteOrDefault(elapsedTicks, 0.0) / safeTime, 0.0, 1.0);
    double easedProgress = progress * progress * (3.0 - 2.0 * progress);
    double referenceRadius = INITIAL_RADIUS + (FINAL_RADIUS - INITIAL_RADIUS) * easedProgress;
    return referenceRadius * DragonVisualScale.orderMissileOrbitRelativeTo(owner);
  }

  private static Vec3 normalizeOrDefault(Vec3 value, Vec3 fallback) {
    if (value == null) {
      return fallback;
    }
    double lengthSqr = value.lengthSqr();
    return Double.isFinite(lengthSqr) && lengthSqr > 1.0E-12 ? value.normalize() : fallback;
  }

  private static double finiteOrDefault(double value, double fallback) {
    return Double.isFinite(value) ? value : fallback;
  }
}
