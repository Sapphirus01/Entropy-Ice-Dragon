package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.service.EntropyIceAreaService;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAreaService.EntropyBand;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/** A no-save dragon projection that visually dives before a reduction-area damage pulse. */
public final class EntropyAreaDragonProjectionEntity extends Display.ItemDisplay {
  public static final int DIVE_DURATION_TICKS = 32;
  private static final int ATTACK_ANIMATION_COUNT = 2;

  private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
      SynchedEntityData.defineId(
          EntropyAreaDragonProjectionEntity.class, EntityDataSerializers.OPTIONAL_UUID);
  private static final EntityDataAccessor<Integer> DATA_ENTROPY_BAND =
      SynchedEntityData.defineId(
          EntropyAreaDragonProjectionEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> DATA_ATTACK_ANIMATION =
      SynchedEntityData.defineId(
          EntropyAreaDragonProjectionEntity.class, EntityDataSerializers.INT);
  private static final DustParticleOptions LOW_DUST =
      new DustParticleOptions(new Vector3f(0.45F, 0.86F, 1.0F), 0.65F);
  private static final DustParticleOptions NORMAL_DUST =
      new DustParticleOptions(new Vector3f(0.28F, 0.52F, 0.96F), 0.65F);
  private static final DustParticleOptions HIGH_DUST =
      new DustParticleOptions(new Vector3f(0.56F, 0.28F, 0.92F), 0.65F);

  private UUID targetUuid;
  private Vec3 diveStart = Vec3.ZERO;
  private float pendingDamage;
  private int lifeTicks;

  public EntropyAreaDragonProjectionEntity(EntityType<?> entityType, Level level) {
    super(entityType, level);
    this.setNoGravity(true);
    this.noPhysics = true;
    this.noCulling = true;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
    super.defineSynchedData(builder);
    builder.define(DATA_OWNER_UUID, Optional.empty());
    builder.define(DATA_ENTROPY_BAND, EntropyBand.NORMAL.ordinal());
    builder.define(DATA_ATTACK_ANIMATION, 0);
  }

  public void configure(
      ServerPlayer owner, LivingEntity target, EntropyBand entropyBand, Vec3 start, float damage) {
    if (this.level().isClientSide) {
      return;
    }
    this.entityData.set(DATA_OWNER_UUID, Optional.of(owner.getUUID()));
    this.entityData.set(DATA_ENTROPY_BAND, entropyBand.ordinal());
    this.entityData.set(
        DATA_ATTACK_ANIMATION, owner.serverLevel().random.nextInt(ATTACK_ANIMATION_COUNT));
    this.targetUuid = target.getUUID();
    this.diveStart = start;
    this.pendingDamage = damage;
    this.setPos(start.x, start.y, start.z);
  }

  @Override
  public void tick() {
    super.tick();
    this.setNoGravity(true);
    this.lifeTicks++;
    if (this.level().isClientSide) {
      spawnClientTrail();
    } else {
      tickServerDive();
    }
  }

  @Override
  public boolean shouldBeSaved() {
    return false;
  }

  public Optional<UUID> ownerUuid() {
    return this.entityData.get(DATA_OWNER_UUID);
  }

  public EntropyBand entropyBand() {
    int ordinal =
        Math.clamp(this.entityData.get(DATA_ENTROPY_BAND), 0, EntropyBand.values().length - 1);
    return EntropyBand.values()[ordinal];
  }

  public int lifeTicks() {
    return this.lifeTicks;
  }

  public int attackAnimationIndex() {
    return Math.clamp(this.entityData.get(DATA_ATTACK_ANIMATION), 0, ATTACK_ANIMATION_COUNT - 1);
  }

  private void tickServerDive() {
    if (!(this.level() instanceof ServerLevel level)
        || this.targetUuid == null
        || this.ownerUuid().isEmpty()) {
      this.discard();
      return;
    }

    Entity targetEntity = level.getEntity(this.targetUuid);
    Player ownerPlayer = level.getPlayerByUUID(this.ownerUuid().orElseThrow());
    if (!(targetEntity instanceof LivingEntity target)
        || target instanceof Player
        || !(ownerPlayer instanceof ServerPlayer owner)
        || !target.isAlive()
        || target.isRemoved()) {
      this.discard();
      return;
    }

    Vec3 targetCenter =
        target.position().add(0.0, Math.max(0.35, target.getBbHeight() * 0.48), 0.0);
    double progress = Math.clamp(this.lifeTicks / (double) DIVE_DURATION_TICKS, 0.0, 1.0);
    double diveProgress = Math.clamp((progress - 0.08) / 0.84, 0.0, 1.0);
    double eased = smootheststep(diveProgress);
    Vec3 directPath = this.diveStart.lerp(targetCenter, eased);
    Vec3 pathDelta = targetCenter.subtract(this.diveStart);
    Vec3 horizontalPath = new Vec3(pathDelta.x, 0.0, pathDelta.z);
    Vec3 curveDirection =
        horizontalPath.lengthSqr() > 1.0E-6
            ? new Vec3(-horizontalPath.z, 0.0, horizontalPath.x).normalize()
            : Vec3.ZERO;
    double arc = Math.sin(Math.PI * eased);
    double hoverFade = 1.0 - smoothstep(Math.clamp(progress / 0.16, 0.0, 1.0));
    Vec3 hoverOffset =
        new Vec3(
            Math.cos(this.lifeTicks * 0.24) * 0.16 * hoverFade,
            Math.sin(this.lifeTicks * 0.31) * 0.09 * hoverFade,
            Math.sin(this.lifeTicks * 0.24) * 0.16 * hoverFade);
    Vec3 nextPosition =
        directPath.add(curveDirection.scale(arc * 0.72)).add(0.0, arc * 0.82, 0.0).add(hoverOffset);
    Vec3 direction = targetCenter.subtract(nextPosition);
    if (direction.horizontalDistanceSqr() > 1.0E-6) {
      this.setYRot((float) (Math.atan2(-direction.x, direction.z) * 180.0 / Math.PI));
    }
    if (direction.lengthSqr() > 1.0E-6) {
      this.setXRot(
          (float) (Math.atan2(-direction.y, direction.horizontalDistance()) * 180.0 / Math.PI));
    }
    this.setPos(nextPosition.x, nextPosition.y, nextPosition.z);

    if (this.lifeTicks >= DIVE_DURATION_TICKS) {
      EntropyIceAreaService.completeReductionStrike(
          owner, target, this.pendingDamage, this.entropyBand());
      this.discard();
    }
  }

  private void spawnClientTrail() {
    DustParticleOptions dust =
        switch (this.entropyBand()) {
          case LOW -> LOW_DUST;
          case NORMAL -> NORMAL_DUST;
          case HIGH -> HIGH_DUST;
        };
    this.level().addParticle(dust, this.getX(), this.getY(), this.getZ(), 0.0, 0.005, 0.0);
    if (this.lifeTicks % 3 == 0) {
      this.level()
          .addParticle(
              ParticleTypes.SNOWFLAKE, this.getX(), this.getY(), this.getZ(), 0.0, -0.008, 0.0);
    }
    if (this.lifeTicks % 5 == 0) {
      this.level()
          .addParticle(
              ParticleTypes.REVERSE_PORTAL,
              this.getX(),
              this.getY(),
              this.getZ(),
              0.0,
              -0.012,
              0.0);
    }
  }

  private static double smoothstep(double value) {
    double clamped = Math.clamp(value, 0.0, 1.0);
    return clamped * clamped * (3.0 - 2.0 * clamped);
  }

  /** Seventh-order interpolation keeps velocity, acceleration, and jerk continuous at both ends. */
  private static double smootheststep(double value) {
    double clamped = Math.clamp(value, 0.0, 1.0);
    double squared = clamped * clamped;
    double fourth = squared * squared;
    return fourth * (35.0 - 84.0 * clamped + 70.0 * squared - 20.0 * squared * clamped);
  }
}
