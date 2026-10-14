package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.ExileService;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/** Non-persistent, owner-derived visual for entropy reverse scale. */
public class OrbitingEntropyIceScaleItemDisplayEntity extends Display.ItemDisplay {
  private static final EntityDataAccessor<Optional<UUID>> DATA_TARGET_PLAYER_UUID =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.OPTIONAL_UUID);
  private static final EntityDataAccessor<Float> DATA_RADIUS =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Float> DATA_SPEED =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Float> DATA_Y_OFFSET =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Vector3f> DATA_AXIS =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.VECTOR3);
  private static final EntityDataAccessor<Vector3f> DATA_START_OFFSET =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.VECTOR3);
  private static final EntityDataAccessor<Boolean> DATA_RETURNING =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.BOOLEAN);

  private static final int ENTRY_TICKS = 12;
  private static final int RETURN_TICKS = 8;
  private static final int PARTICLE_INTERVAL_TICKS = 4;

  private int clientParticleTimer;
  private int clientEntryTicks;
  private int clientReturnTicks;
  private float clientAngle;
  private float clientYOffset;
  private double clientReturnRadius = 1.0;
  private int serverReturnTicks;

  public OrbitingEntropyIceScaleItemDisplayEntity(EntityType<?> entityType, Level level) {
    super(entityType, level);
    this.setNoGravity(true);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
    super.defineSynchedData(builder);
    builder.define(DATA_TARGET_PLAYER_UUID, Optional.empty());
    builder.define(DATA_RADIUS, 1.0F);
    builder.define(DATA_SPEED, 0.1F);
    builder.define(DATA_Y_OFFSET, 0.1F);
    builder.define(DATA_AXIS, new Vector3f(0.0F, 1.0F, 0.0F));
    builder.define(DATA_START_OFFSET, new Vector3f(1.0F, 0.0F, 0.0F));
    builder.define(DATA_RETURNING, false);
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
  public boolean shouldBeSaved() {
    return false;
  }

  @Override
  public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
    if (!this.level().isClientSide) {
      super.lerpTo(x, y, z, yRot, xRot, steps);
    }
  }

  private void tickClient() {
    UUID playerId = getTargetPlayerUUID();
    if (playerId == null) {
      return;
    }
    Player target = this.level().getPlayerByUUID(playerId);
    if (target == null || !target.isAlive()) {
      return;
    }

    float speed = this.entityData.get(DATA_SPEED);
    // Rewind the existing orbit while contracting instead of continuing its forward spin.
    float directionMultiplier = isReturning() ? -1.8F : 1.0F;
    this.clientAngle = wrapRadians(this.clientAngle + speed * directionMultiplier);
    this.clientYOffset = wrapRadians(this.clientYOffset + speed * 0.7F * directionMultiplier);

    Vector3f axisData = this.entityData.get(DATA_AXIS);
    Vector3f offsetData = this.entityData.get(DATA_START_OFFSET);
    Vec3 axis = new Vec3(axisData.x, axisData.y, axisData.z);
    Vec3 startOffset = new Vec3(offsetData.x, offsetData.y, offsetData.z);
    Vec3 center = OrbitingEntropyIceScaleItemDisplayManager.orbitCenter(target);
    Vec3 direction =
        rotateAroundAxis(
            startOffset,
            axis,
            this.clientAngle,
            this.clientYOffset + this.entityData.get(DATA_Y_OFFSET));

    double scale;
    if (isReturning()) {
      if (this.clientReturnTicks == 0) {
        this.clientReturnRadius = smooth(this.clientEntryTicks / (double) ENTRY_TICKS);
      }
      this.clientReturnTicks = Math.min(RETURN_TICKS, this.clientReturnTicks + 1);
      scale =
          this.clientReturnRadius * (1.0 - smooth(this.clientReturnTicks / (double) RETURN_TICKS));
    } else {
      this.clientEntryTicks = Math.min(ENTRY_TICKS, this.clientEntryTicks + 1);
      scale = smooth(this.clientEntryTicks / (double) ENTRY_TICKS);
    }
    double radius = this.entityData.get(DATA_RADIUS) * Math.max(0.0, scale);
    Vec3 position = center.add(direction.scale(radius));
    this.setOldPosAndRot();
    this.setPos(position.x, position.y, position.z);
    this.lookAt(EntityAnchorArgument.Anchor.EYES, center);

    if (++this.clientParticleTimer
        >= DragonVisualScale.particleInterval(target, PARTICLE_INTERVAL_TICKS)) {
      this.clientParticleTimer = 0;
      Vec3 motion = isReturning() ? center.subtract(position).scale(0.08) : Vec3.ZERO;
      this.level()
          .addParticle(
              isReturning() ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.DRAGON_BREATH,
              this.getX(),
              this.getY(),
              this.getZ(),
              motion.x,
              motion.y,
              motion.z);
    }
  }

  private void tickServer() {
    UUID playerId = getTargetPlayerUUID();
    if (playerId == null) {
      this.discard();
      return;
    }
    Player target = this.level().getPlayerByUUID(playerId);
    if (target == null || !target.isAlive() || target.isRemoved()) {
      this.discard();
      return;
    }

    Vec3 center = OrbitingEntropyIceScaleItemDisplayManager.orbitCenter(target);
    this.setPos(center.x, center.y, center.z);
    if (isReturning()) {
      if (++this.serverReturnTicks >= RETURN_TICKS) {
        this.discard();
      }
      return;
    }
    if (!target.hasEffect(EIDEffects.ENTROPY_ICE_SCALE_EFFECT) || ExileService.isExiled(target)) {
      this.discard();
    }
  }

  public UUID getTargetPlayerUUID() {
    return this.entityData.get(DATA_TARGET_PLAYER_UUID).orElse(null);
  }

  public Player getTargetPlayer() {
    UUID playerId = getTargetPlayerUUID();
    return playerId == null ? null : this.level().getPlayerByUUID(playerId);
  }

  public boolean isReturning() {
    return this.entityData.get(DATA_RETURNING);
  }

  /** Pure render interpolation; rendering never advances the orbit or its lifecycle. */
  public float appearanceScale(float partialTick) {
    double entry =
        this.clientEntryTicks >= ENTRY_TICKS
            ? 1.0
            : smooth((this.clientEntryTicks - 1.0 + partialTick) / ENTRY_TICKS);
    double returning =
        isReturning()
            ? 1.0 - smooth((this.clientReturnTicks - 1.0 + partialTick) / RETURN_TICKS)
            : 1.0;
    return (float) ((0.2 + 0.8 * entry) * returning);
  }

  public void beginReturn() {
    if (!this.level().isClientSide) {
      this.entityData.set(DATA_RETURNING, true);
    }
  }

  public void setTargetPlayer(Player player) {
    if (!this.level().isClientSide) {
      this.entityData.set(DATA_TARGET_PLAYER_UUID, Optional.of(player.getUUID()));
    }
  }

  public void setDisplayItem(ItemStack itemStack) {
    this.getSlot(0).set(itemStack);
  }

  public void setOrbit(Vec3 axis, Vec3 startOffset, double radius, double speed, double yOffset) {
    if (this.level().isClientSide) {
      return;
    }
    this.entityData.set(DATA_RADIUS, (float) radius);
    this.entityData.set(DATA_SPEED, (float) speed);
    this.entityData.set(DATA_Y_OFFSET, (float) yOffset);
    this.entityData.set(DATA_AXIS, new Vector3f((float) axis.x, (float) axis.y, (float) axis.z));
    this.entityData.set(
        DATA_START_OFFSET,
        new Vector3f((float) startOffset.x, (float) startOffset.y, (float) startOffset.z));
  }

  private static float wrapRadians(float value) {
    float fullTurn = (float) (Math.PI * 2.0);
    return (value % fullTurn + fullTurn) % fullTurn;
  }

  private static double smooth(double progress) {
    double clamped = Math.clamp(progress, 0.0, 1.0);
    return clamped * clamped * (3.0 - 2.0 * clamped);
  }

  private static Vec3 rotateAroundAxis(Vec3 vector, Vec3 axis, double angle, float yOffset) {
    double cosine = Math.cos(angle);
    double sine = Math.sin(angle);
    Vec3 rotated = vector.scale(cosine).add(axis.cross(vector).scale(sine));
    Vec3 verticalOffset = new Vec3(0.0, Math.sin(yOffset), 0.0).scale(0.3).add(0.0, -0.35, 0.0);
    return rotated.add(verticalOffset);
  }
}
