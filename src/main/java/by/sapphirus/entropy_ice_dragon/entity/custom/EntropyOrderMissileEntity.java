package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler.EntropyRange;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.service.TimeStopService;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public class EntropyOrderMissileEntity extends AbstractArrow {
  private static final EntityDataAccessor<Long> DATA_ORBIT_EPOCH =
      SynchedEntityData.defineId(EntropyOrderMissileEntity.class, EntityDataSerializers.LONG);

  private static final String ABILITY_AMPLIFIER_TAG = "AbilityAmplifier";
  private static final String ENTROPY_SNAPSHOT_TAG = "EntropySnapshot";
  private static final String ENTROPY_RANGE_TAG = "EntropyRange";
  private static final String LAUNCH_X_TAG = "LaunchX";
  private static final String LAUNCH_Y_TAG = "LaunchY";
  private static final String LAUNCH_Z_TAG = "LaunchZ";
  private static final String HAS_LAUNCHED_TAG = "HasLaunched";
  private static final String FLIGHT_TICKS_TAG = "FlightTicks";
  private static final String DISPLAY_PROJECTILE_UUID_TAG = "DisplayProjectileUuid";

  private static final int MAX_FLIGHT_TICKS = 120;
  private static final double MAX_DISTANCE = 80.0;
  private static final double NORMAL_SPEED = 2.0;
  private static final double HIGH_ENTROPY_SPEED = 3.0;

  private int abilityAmplifier;
  private double entropySnapshot;
  private EntropyRange entropyRange = EntropyRange.LOW;
  private double speed = NORMAL_SPEED;
  private Vec3 launchPosition;
  private boolean hasLaunched;
  private int flightTicks;
  private UUID displayProjectileUuid;
  private boolean cleanupStarted;
  private double clientTrailParticleBudget;
  public Vec2 groundedOffset = Vec2.ZERO;

  public EntropyOrderMissileEntity(
      EntityType<? extends AbstractArrow> ignoredEntityType, Level level) {
    super(EIDEntities.ENTROPY_ORDER_MISSILE.get(), level);
    configureProjectile();
  }

  public EntropyOrderMissileEntity(LivingEntity shooter, Level level) {
    super(
        EIDEntities.ENTROPY_ORDER_MISSILE.get(),
        shooter,
        level,
        new ItemStack(EIDItems.ENTROPY_ICICLE.get()),
        null);
    configureProjectile();
    prepareLaunch(shooter);
  }

  public EntropyOrderMissileEntity(Level level, double x, double y, double z) {
    super(EIDEntities.ENTROPY_ORDER_MISSILE.get(), level);
    configureProjectile();
    this.setPos(x, y, z);
  }

  public EntropyOrderMissileEntity(
      LivingEntity shooter, Level level, double x, double y, double z) {
    this(shooter, level, x, y, z, 0, 0.0);
  }

  public EntropyOrderMissileEntity(
      LivingEntity shooter,
      Level level,
      double x,
      double y,
      double z,
      int abilityAmplifier,
      double entropySnapshot) {
    super(
        EIDEntities.ENTROPY_ORDER_MISSILE.get(),
        shooter,
        level,
        new ItemStack(EIDItems.ENTROPY_ICICLE.get()),
        null);
    configureProjectile();
    this.setPos(x, y, z);
    this.abilityAmplifier = Math.clamp(abilityAmplifier, 0, 3);
    this.entropySnapshot = EntropyAttachmentHandler.clamp(entropySnapshot);
    this.entropyRange = EntropyAttachmentHandler.classifyMissileRange(this.entropySnapshot);
    this.speed = speedFor(this.entropyRange);
    this.launchPosition = this.position();
    this.displayProjectileUuid = this.getUUID();
    prepareLaunch(shooter);
  }

  /** Tracking starts before onAddedToLevel, so the spawn packet must already contain motion. */
  private void prepareLaunch(LivingEntity owner) {
    if (!this.level().isClientSide) {
      this.entityData.set(DATA_ORBIT_EPOCH, this.level().getGameTime());
      Vec3 direction = owner.getLookAngle();
      this.shoot(direction.x, direction.y, direction.z, (float) this.speed, 0.0F);
    }
  }

  private void configureProjectile() {
    this.pickup = Pickup.DISALLOWED;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(DATA_ORBIT_EPOCH, -1L);
  }

  @Override
  public void onAddedToLevel() {
    super.onAddedToLevel();
    if (this.level().isClientSide || this.hasLaunched) {
      return;
    }

    if (!(this.level() instanceof ServerLevel serverLevel)) {
      finish(false);
      return;
    }

    LivingEntity owner = getValidOwner();
    if (owner == null) {
      finish(false);
      return;
    }

    if (this.launchPosition == null) {
      this.launchPosition = this.position();
    }
    if (this.displayProjectileUuid == null) {
      this.displayProjectileUuid = this.getUUID();
    }
    this.flightTicks = 0;
    if (!hasOrbitEpoch()) {
      prepareLaunch(owner);
    }

    Vec3 targetPos = getTargetedEntityOrBlockPos(owner, MAX_DISTANCE);
    double distance = targetPos.distanceTo(owner.getEyePosition());
    double flightTime = Math.max(1.0, distance / this.speed);
    int displayCount = this.abilityAmplifier + 1;
    double angleStep = Math.PI * 2.0 / displayCount;
    ItemStack fragmentStack = EIDItems.ENTROPY_ICICLE.get().getDefaultInstance();
    fragmentStack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(2));
    for (int i = 0; i < displayCount; i++) {
      OrbitingEntropyOrderMissileItemDisplayManager.getInstance()
          .createOrbitingItem(
              owner, this, serverLevel, fragmentStack.copy(), 0.3, angleStep * i, flightTime);
    }

    Vec3 direction = owner.getLookAngle();
    this.hasLaunched = true;
    EIDSoundscapes.playOrderMissileLaunch(
        serverLevel, this.position(), this.entropyRange == EntropyRange.ABOVE_CORE);
    spawnLaunchRibbon(serverLevel, owner, direction);
  }

  private void spawnLaunchRibbon(ServerLevel level, LivingEntity owner, Vec3 direction) {
    DustParticleOptions dust =
        this.entropyRange == EntropyRange.ABOVE_CORE
            ? new DustParticleOptions(new Vector3f(0.49F, 0.25F, 0.87F), 0.5F)
            : new DustParticleOptions(new Vector3f(0.40F, 0.80F, 1.0F), 0.5F);
    double scale = Math.clamp(owner.getScale(), 0.5F, 3.0F);
    // A short muzzle wake bridges the charge ring and the unchanged eye-origin projectile.
    for (int step = 1; step <= 5; step++) {
      Vec3 point = owner.getEyePosition().add(direction.scale(step * 0.22 * scale));
      double spread = (0.14 - step * 0.018) * scale;
      level.sendParticles(dust, point.x, point.y, point.z, 2, spread, spread, spread, 0.0);
    }
  }

  @Override
  public void addAdditionalSaveData(@NotNull CompoundTag tag) {
    super.addAdditionalSaveData(tag);
    tag.putInt(ABILITY_AMPLIFIER_TAG, Math.clamp(this.abilityAmplifier, 0, 3));
    tag.putDouble(ENTROPY_SNAPSHOT_TAG, EntropyAttachmentHandler.clamp(this.entropySnapshot));
    tag.putString(ENTROPY_RANGE_TAG, this.entropyRange.name());
    if (this.launchPosition != null) {
      tag.putDouble(LAUNCH_X_TAG, this.launchPosition.x);
      tag.putDouble(LAUNCH_Y_TAG, this.launchPosition.y);
      tag.putDouble(LAUNCH_Z_TAG, this.launchPosition.z);
    }
    tag.putBoolean(HAS_LAUNCHED_TAG, this.hasLaunched);
    tag.putInt(FLIGHT_TICKS_TAG, Math.clamp(this.flightTicks, 0, MAX_FLIGHT_TICKS));
    tag.putUUID(
        DISPLAY_PROJECTILE_UUID_TAG,
        this.displayProjectileUuid == null ? this.getUUID() : this.displayProjectileUuid);
  }

  @Override
  public void readAdditionalSaveData(@NotNull CompoundTag tag) {
    super.readAdditionalSaveData(tag);
    this.abilityAmplifier = Math.clamp(tag.getInt(ABILITY_AMPLIFIER_TAG), 0, 3);
    this.entropySnapshot = EntropyAttachmentHandler.clamp(tag.getDouble(ENTROPY_SNAPSHOT_TAG));
    this.entropyRange = readEntropyRange(tag);
    this.speed = speedFor(this.entropyRange);

    if (tag.contains(LAUNCH_X_TAG, Tag.TAG_ANY_NUMERIC)
        && tag.contains(LAUNCH_Y_TAG, Tag.TAG_ANY_NUMERIC)
        && tag.contains(LAUNCH_Z_TAG, Tag.TAG_ANY_NUMERIC)) {
      this.launchPosition =
          new Vec3(
              tag.getDouble(LAUNCH_X_TAG),
              tag.getDouble(LAUNCH_Y_TAG),
              tag.getDouble(LAUNCH_Z_TAG));
    } else {
      this.launchPosition = this.position();
    }

    // Legacy saves did not carry this flag. Treat them as already launched to avoid duplicate fire.
    this.hasLaunched =
        tag.contains(HAS_LAUNCHED_TAG, Tag.TAG_BYTE) ? tag.getBoolean(HAS_LAUNCHED_TAG) : true;
    this.flightTicks =
        this.hasLaunched && tag.contains(FLIGHT_TICKS_TAG, Tag.TAG_ANY_NUMERIC)
            ? Math.clamp(tag.getInt(FLIGHT_TICKS_TAG), 0, MAX_FLIGHT_TICKS)
            : 0;
    this.entityData.set(
        DATA_ORBIT_EPOCH, this.hasLaunched ? this.level().getGameTime() - this.flightTicks : -1L);
    this.displayProjectileUuid =
        tag.hasUUID(DISPLAY_PROJECTILE_UUID_TAG)
            ? tag.getUUID(DISPLAY_PROJECTILE_UUID_TAG)
            : this.getUUID();
  }

  @Override
  public void tick() {
    if (!this.level().isClientSide) {
      if (getValidOwner() == null) {
        finish(false);
        return;
      }
      if (this.launchPosition != null
          && this.position().distanceToSqr(this.launchPosition) > MAX_DISTANCE * MAX_DISTANCE) {
        finish(true);
        return;
      }
      if (!this.isGrounded()) {
        this.level().broadcastEntityEvent(this, (byte) 5);
      }
    }
    super.tick();
    if (!this.level().isClientSide && !this.isRemoved() && this.hasLaunched) {
      this.flightTicks = Math.min(MAX_FLIGHT_TICKS, this.flightTicks + 1);
      if (this.flightTicks >= MAX_FLIGHT_TICKS) {
        finish(true);
      }
    }
  }

  @Override
  protected void onHitEntity(@NotNull EntityHitResult result) {
    if (this.level().isClientSide) {
      return;
    }

    Entity target = result.getEntity();
    Entity owner = this.getOwner();
    Holder<DamageType> damageType =
        this.level()
            .registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE)
            .getHolderOrThrow(EIDDamageTypes.ENTROPY_ORDER_MISSILE);
    target.hurt(new DamageSource(damageType, this, owner), calculateDamage());

    if (target instanceof LivingEntity livingTarget) {
      if (this.entropyRange == EntropyRange.ABOVE_CORE) {
        clearOtherEffects(livingTarget);
      } else {
        weakenOtherEffects(livingTarget);
      }
      TimeStopService.apply(
          livingTarget,
          80 * (this.abilityAmplifier + 1),
          this.abilityAmplifier + 1,
          this.entropyRange);
    }

    finish(true);
  }

  @Override
  protected void onHitBlock(@NotNull BlockHitResult result) {
    super.onHitBlock(result);
    this.groundedOffset = new Vec2(this.getXRot(), this.getYRot());
    if (!this.level().isClientSide) {
      finish(true);
    }
  }

  @Override
  public void remove(@NotNull RemovalReason reason) {
    if (!this.level().isClientSide && reason.shouldDestroy()) {
      cleanupDisplays();
    }
    super.remove(reason);
  }

  @Override
  public void handleEntityEvent(byte id) {
    if (id == 5) {
      this.clientTrailParticleBudget =
          Math.min(
              4.0,
              this.clientTrailParticleBudget
                  + DragonVisualScale.particleDensityMultiplier(this.getOwner()));
      int particleCount = (int) this.clientTrailParticleBudget;
      this.clientTrailParticleBudget -= particleCount;
      for (int i = 0; i < particleCount; i++) {
        this.level()
            .addParticle(
                ParticleTypes.END_ROD,
                this.getX(),
                this.getY(),
                this.getZ(),
                (this.random.nextDouble() - 0.5) * 0.015,
                (this.random.nextDouble() - 0.5) * 0.015,
                (this.random.nextDouble() - 0.5) * 0.015);
      }
    } else if (id == 6) {
      int particleCount = DragonVisualScale.particleCount(this.getOwner(), 20);
      for (int i = 0; i < particleCount; i++) {
        this.level()
            .addParticle(
                ParticleTypes.SNOWFLAKE,
                this.getX(),
                this.getY(),
                this.getZ(),
                (this.random.nextDouble() - 0.5) * 0.5,
                (this.random.nextDouble() - 0.5) * 0.5,
                (this.random.nextDouble() - 0.5) * 0.5);
      }
    } else {
      super.handleEntityEvent(id);
    }
  }

  @Override
  protected double getDefaultGravity() {
    return 0.0;
  }

  @Override
  protected float getWaterInertia() {
    return 0.99F;
  }

  @Override
  protected @NotNull ItemStack getDefaultPickupItem() {
    return new ItemStack(EIDItems.ENTROPY_ICICLE.get());
  }

  public boolean isGrounded() {
    return this.inGround;
  }

  public float getRenderingRotation() {
    return getRenderingRotation(0.0F);
  }

  /** Pure presentation time: repeated render passes cannot accelerate the projectile. */
  public float getRenderingRotation(float partialTick) {
    return ((this.tickCount + Math.clamp(partialTick, 0.0F, 1.0F)) * 0.5F) % 360.0F;
  }

  public long getOrbitElapsedTicks() {
    if (!hasOrbitEpoch()) {
      return 0L;
    }
    long elapsedTicks = this.level().getGameTime() - this.entityData.get(DATA_ORBIT_EPOCH);
    return Math.min(MAX_FLIGHT_TICKS, Math.max(0L, elapsedTicks));
  }

  public boolean hasOrbitEpoch() {
    return this.entityData.get(DATA_ORBIT_EPOCH) >= 0L;
  }

  private LivingEntity getValidOwner() {
    Entity owner = this.getOwner();
    if (owner instanceof LivingEntity livingOwner
        && livingOwner.isAlive()
        && !livingOwner.isRemoved()
        && livingOwner.level() == this.level()) {
      return livingOwner;
    }
    return null;
  }

  private float calculateDamage() {
    float baseDamage = 10.0F * (this.abilityAmplifier + 1);
    return switch (this.entropyRange) {
      case LOW -> baseDamage;
      case NORMAL -> baseDamage * 1.2F;
      case ABOVE_CORE -> baseDamage * 1.5F;
    };
  }

  private void clearOtherEffects(LivingEntity target) {
    List<MobEffectInstance> effects = new ArrayList<>(target.getActiveEffects());
    for (MobEffectInstance effect : effects) {
      if (!effect.is(EIDEffects.TIME_STOP_EFFECT)) {
        target.removeEffect(effect.getEffect());
      }
    }
  }

  private void weakenOtherEffects(LivingEntity target) {
    int remainingPercent = 100 - (this.abilityAmplifier + 1) * 20;
    List<MobEffectInstance> effects = new ArrayList<>(target.getActiveEffects());
    for (MobEffectInstance effect : effects) {
      if (effect.is(EIDEffects.TIME_STOP_EFFECT)) {
        continue;
      }

      MobEffectInstance weakened = weakenEffect(effect, remainingPercent);
      if (target.removeEffect(effect.getEffect()) && weakened != null) {
        target.addEffect(weakened);
      }
    }
  }

  private MobEffectInstance weakenEffect(MobEffectInstance original, int remainingPercent) {
    Tag saved = original.save();
    if (!(saved instanceof CompoundTag savedEffect)) {
      return null;
    }
    if (!weakenEffectDetails(savedEffect, remainingPercent)) {
      return null;
    }
    MobEffectInstance loaded = MobEffectInstance.load(savedEffect);
    if (loaded != null) {
      return loaded;
    }
    return new MobEffectInstance(
        original.getEffect(),
        Math.max(1, (int) ((long) original.getDuration() * remainingPercent / 100L)),
        Math.max(0, original.getAmplifier() - 1),
        original.isAmbient(),
        original.isVisible(),
        original.showIcon());
  }

  private boolean weakenEffectDetails(CompoundTag details, int remainingPercent) {
    int duration = details.getInt("duration");
    int amplifier = details.getInt("amplifier");
    if (duration <= 0 || amplifier <= 0) {
      return false;
    }

    int shortenedDuration = (int) ((long) duration * remainingPercent / 100L);
    if (shortenedDuration <= 0) {
      return false;
    }
    details.putInt("duration", shortenedDuration);
    details.putInt("amplifier", amplifier - 1);

    if (details.contains("hidden_effect", Tag.TAG_COMPOUND)) {
      CompoundTag hiddenEffect = details.getCompound("hidden_effect");
      if (!weakenEffectDetails(hiddenEffect, remainingPercent)) {
        details.remove("hidden_effect");
      }
    }
    return true;
  }

  private void finish(boolean showImpact) {
    if (this.level().isClientSide || this.isRemoved()) {
      return;
    }
    if (showImpact) {
      EIDSoundscapes.playOrderMissileImpact(
          this.level(), this.position(), this.entropyRange == EntropyRange.ABOVE_CORE);
      this.level().broadcastEntityEvent(this, (byte) 6);
    }
    cleanupDisplays();
    this.discard();
  }

  private void cleanupDisplays() {
    if (this.cleanupStarted || !(this.level() instanceof ServerLevel serverLevel)) {
      return;
    }
    this.cleanupStarted = true;
    UUID projectileUuid =
        this.displayProjectileUuid == null ? this.getUUID() : this.displayProjectileUuid;
    OrbitingEntropyOrderMissileItemDisplayManager.getInstance()
        .destroyForProjectile(serverLevel, projectileUuid, this.position());
  }

  private Vec3 getTargetedEntityOrBlockPos(LivingEntity shooter, double maxDistance) {
    Vec3 eyePos = shooter.getEyePosition();
    Vec3 lookAngle = shooter.getLookAngle();
    Vec3 endPos = eyePos.add(lookAngle.scale(maxDistance));
    AABB searchBox =
        shooter.getBoundingBox().expandTowards(lookAngle.scale(maxDistance)).inflate(1.0);

    double closestDistance = Double.MAX_VALUE;
    Vec3 closestTarget = null;
    List<Entity> candidates =
        shooter
            .level()
            .getEntities(shooter, searchBox, candidate -> candidate instanceof LivingEntity);
    for (Entity candidate : candidates) {
      Optional<Vec3> hitPoint = candidate.getBoundingBox().clip(eyePos, endPos);
      Vec3 hitLocation = hitPoint.orElse(null);
      if (hitLocation != null) {
        double distance = hitLocation.distanceToSqr(eyePos);
        if (distance < closestDistance) {
          closestDistance = distance;
          closestTarget = hitLocation;
        }
      }
    }
    if (closestTarget != null) {
      return closestTarget;
    }

    ClipContext context =
        new ClipContext(eyePos, endPos, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, shooter);
    BlockHitResult blockHitResult = shooter.level().clip(context);
    return blockHitResult.getType() == HitResult.Type.BLOCK ? blockHitResult.getLocation() : endPos;
  }

  private static EntropyRange readEntropyRange(CompoundTag tag) {
    if (tag.contains(ENTROPY_RANGE_TAG, Tag.TAG_STRING)) {
      try {
        return EntropyRange.valueOf(tag.getString(ENTROPY_RANGE_TAG));
      } catch (IllegalArgumentException ignored) {
        // Fall through to the clamped entropy snapshot.
      }
    }
    return EntropyAttachmentHandler.classifyMissileRange(
        EntropyAttachmentHandler.clamp(tag.getDouble(ENTROPY_SNAPSHOT_TAG)));
  }

  private static double speedFor(EntropyRange entropyRange) {
    return entropyRange == EntropyRange.ABOVE_CORE ? HIGH_ENTROPY_SPEED : NORMAL_SPEED;
  }
}
