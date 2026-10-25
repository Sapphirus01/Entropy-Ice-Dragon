package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** A non-persistent visual with client-derived rendering and a server-authoritative position. */
public class OrbitingMirrorImageItemDisplayEntity extends Display.ItemDisplay {
  private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
      SynchedEntityData.defineId(
          OrbitingMirrorImageItemDisplayEntity.class, EntityDataSerializers.OPTIONAL_UUID);
  private static final EntityDataAccessor<Integer> DATA_OWNER_ID =
      SynchedEntityData.defineId(
          OrbitingMirrorImageItemDisplayEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> DATA_PROJECTION_INDEX =
      SynchedEntityData.defineId(
          OrbitingMirrorImageItemDisplayEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Boolean> DATA_HIGH_ENTROPY =
      SynchedEntityData.defineId(
          OrbitingMirrorImageItemDisplayEntity.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Vector3f> DATA_RELATIVE_POSITION =
      SynchedEntityData.defineId(
          OrbitingMirrorImageItemDisplayEntity.class, EntityDataSerializers.VECTOR3);

  private static final DustParticleOptions LOW_DUST =
      new DustParticleOptions(new Vector3f(0.38F, 0.78F, 1.0F), 0.65F);
  private static final DustParticleOptions HIGH_DUST =
      new DustParticleOptions(new Vector3f(0.42F, 0.28F, 0.92F), 0.65F);
  private static final int PARTICLE_INTERVAL_TICKS = 6;
  private static final double CLIENT_RELATIVE_LERP = 0.35;
  private static final double VISUAL_VERTICAL_OFFSET = -0.6;
  private static final double MAXIMUM_RENDER_DISTANCE = 128.0;

  private int clientParticleTimer;
  private int clientFormationTicks;
  private int clientCrystalFormationTicks;
  private boolean clientPositionInitialized;
  private Vec3 clientRelativePosition = Vec3.ZERO;

  public OrbitingMirrorImageItemDisplayEntity(EntityType<?> entityType, Level level) {
    super(entityType, level);
    this.setNoGravity(true);
    this.noPhysics = true;
    this.noCulling = true;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
    super.defineSynchedData(builder);
    builder.define(DATA_OWNER_UUID, Optional.empty());
    builder.define(DATA_OWNER_ID, -1);
    builder.define(DATA_PROJECTION_INDEX, -1);
    builder.define(DATA_HIGH_ENTROPY, false);
    builder.define(DATA_RELATIVE_POSITION, new Vector3f());
  }

  @Override
  public void tick() {
    super.tick();
    this.setNoGravity(true);
    if (this.level().isClientSide) {
      tickClientPosition();
      tickClientParticles();
    } else {
      discardIfOwnerIsUnavailable();
    }
  }

  @Override
  public boolean shouldBeSaved() {
    return false;
  }

  @Override
  public boolean shouldRenderAtSqrDistance(double distance) {
    return distance < MAXIMUM_RENDER_DISTANCE * MAXIMUM_RENDER_DISTANCE;
  }

  @Override
  public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
    if (!this.level().isClientSide) {
      super.lerpTo(x, y, z, yRot, xRot, steps);
    }
  }

  public void configure(
      Player owner, int projectionIndex, boolean highEntropy, Vec3 relativePosition) {
    if (this.level().isClientSide) {
      return;
    }
    this.entityData.set(DATA_OWNER_UUID, Optional.of(owner.getUUID()));
    this.entityData.set(DATA_OWNER_ID, owner.getId());
    this.entityData.set(DATA_PROJECTION_INDEX, projectionIndex);
    this.entityData.set(DATA_HIGH_ENTROPY, highEntropy);
    this.entityData.set(
        DATA_RELATIVE_POSITION,
        new Vector3f(
            (float) relativePosition.x, (float) relativePosition.y, (float) relativePosition.z));
  }

  public Optional<UUID> ownerUuid() {
    return this.entityData.get(DATA_OWNER_UUID);
  }

  public int projectionIndex() {
    return this.entityData.get(DATA_PROJECTION_INDEX);
  }

  public boolean highEntropy() {
    return this.entityData.get(DATA_HIGH_ENTROPY);
  }

  public float materialization(float partialTick) {
    if (this.clientFormationTicks >= 12) {
      return 1.0F;
    }
    float progress =
        Math.clamp((this.clientFormationTicks - 1.0F + partialTick) / 12.0F, 0.0F, 1.0F);
    return progress * progress * (3.0F - 2.0F * progress);
  }

  /** Visual-only restart after a confirmed recast; never changes the tracked branch or position. */
  public void restartCrystalFormation() {
    if (this.level().isClientSide) {
      this.clientCrystalFormationTicks = 0;
    }
  }

  public float crystalMaterialization(float partialTick) {
    if (this.clientCrystalFormationTicks >= 12) {
      return 1.0F;
    }
    float progress =
        Math.clamp((this.clientCrystalFormationTicks - 1.0F + partialTick) / 12.0F, 0, 1);
    return progress * progress * (3 - 2 * progress);
  }

  public @Nullable Player resolveOwner() {
    Optional<UUID> ownerUuid = this.ownerUuid();
    if (ownerUuid.isEmpty()) {
      return null;
    }

    Entity ownerById = this.level().getEntity(this.entityData.get(DATA_OWNER_ID));
    if (ownerById instanceof Player player && ownerUuid.get().equals(player.getUUID())) {
      return player;
    }
    return this.level().getPlayerByUUID(ownerUuid.get());
  }

  public void setDisplayItem(ItemStack itemStack) {
    this.getSlot(0).set(itemStack.copy());
  }

  private void tickClientPosition() {
    Player owner = resolveOwner();
    if (owner == null || !owner.isAlive() || owner.isRemoved()) {
      return;
    }
    this.clientFormationTicks = Math.min(12, this.clientFormationTicks + 1);
    this.clientCrystalFormationTicks = Math.min(12, this.clientCrystalFormationTicks + 1);

    Vector3f relativeData = this.entityData.get(DATA_RELATIVE_POSITION);
    Vec3 targetRelative = new Vec3(relativeData.x, relativeData.y, relativeData.z);
    if (!this.clientPositionInitialized) {
      this.clientRelativePosition = targetRelative;
      this.clientPositionInitialized = true;
    } else {
      this.clientRelativePosition =
          this.clientRelativePosition.lerp(targetRelative, CLIENT_RELATIVE_LERP);
    }

    Vec3 position =
        owner.position().add(this.clientRelativePosition).add(0.0, VISUAL_VERTICAL_OFFSET, 0.0);
    this.setOldPosAndRot();
    this.setPos(position.x, position.y, position.z);
    this.yRotO = owner.yRotO;
    this.xRotO = 0.0F;
    this.setYRot(owner.getYRot());
    this.setXRot(0.0F);
  }

  private void tickClientParticles() {
    Player owner = resolveOwner();
    if (owner == null || !owner.isAlive() || owner.isRemoved()) {
      return;
    }
    if (this.clientFormationTicks < 12 && this.clientFormationTicks % 3 == 0) {
      double radius = 0.7 * (1.0 - materialization(1.0F)) + 0.15;
      for (int index = 0; index < 4; index++) {
        double angle = index * Math.PI * 0.5 + this.clientFormationTicks * 0.18;
        Vec3 offset = new Vec3(Math.cos(angle) * radius, radius * 0.6, Math.sin(angle) * radius);
        this.level()
            .addParticle(
                this.highEntropy() ? HIGH_DUST : LOW_DUST,
                this.getX() + offset.x,
                this.getY() + 0.25 + offset.y,
                this.getZ() + offset.z,
                -offset.x * 0.1,
                -offset.y * 0.1,
                -offset.z * 0.1);
      }
    }
    this.clientParticleTimer++;
    if (this.clientParticleTimer
        < DragonVisualScale.particleInterval(owner, PARTICLE_INTERVAL_TICKS)) {
      return;
    }
    this.clientParticleTimer = 0;
    this.level()
        .addParticle(
            this.highEntropy() ? HIGH_DUST : LOW_DUST,
            this.getX(),
            this.getY() + 0.25,
            this.getZ(),
            0.0,
            0.005,
            0.0);
  }

  private void discardIfOwnerIsUnavailable() {
    Player owner = resolveOwner();
    if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != this.level()) {
      this.discard();
    }
  }
}
