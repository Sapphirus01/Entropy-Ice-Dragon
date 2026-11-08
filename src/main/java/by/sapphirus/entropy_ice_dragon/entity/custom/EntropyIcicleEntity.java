package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStormService;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.EntropyIciclePreparationMotion;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/** Shared server-authoritative projectile for condensation items and entropy ice storm. */
public class EntropyIcicleEntity extends AbstractArrow {
  private static final String VISUAL_VARIANT_TAG = "VisualVariant";
  private static final String GAMEPLAY_SOURCE_TAG = "GameplaySource";
  private static final String GROWTH_REMAINING_TAG = "GrowthRemaining";
  private static final String DIRECTION_X_TAG = "DirectionX";
  private static final String DIRECTION_Y_TAG = "DirectionY";
  private static final String DIRECTION_Z_TAG = "DirectionZ";
  private static final String LAUNCH_X_TAG = "LaunchX";
  private static final String LAUNCH_Y_TAG = "LaunchY";
  private static final String LAUNCH_Z_TAG = "LaunchZ";
  private static final String HAS_LAUNCHED_TAG = "HasLaunched";
  private static final String FLIGHT_TICKS_TAG = "FlightTicks";
  private static final String ORBIT_HANDOFF_TAG = "OrbitHandoff";
  private static final String STORM_RELEASE_TAG = "StormRelease";

  private static final int MAX_GROWTH_TICKS = 30;
  private static final int MAX_FLIGHT_TICKS = 120;
  private static final double MAX_DISTANCE = 80.0;
  private static final double STORM_RELEASE_DISTANCE = 24.0;
  private static final float STORM_RELEASE_BLEND_TICKS = 5.0F;
  private static final double TARGETING_DISTANCE = 128.0;
  private static final float SPEED = 1.2F;
  private static final float NORMAL_DAMAGE = 10.0F;
  private static final double CHAOS_MAX_HEALTH_FRACTION = 0.07;
  private static final double MIN_DIRECTION_LENGTH_SQR = 1.0E-12;

  private static final DustParticleOptions NORMAL_DUST =
      new DustParticleOptions(new Vector3f(0.38F, 0.78F, 1.0F), 0.7F);
  private static final DustParticleOptions CHAOS_DUST =
      new DustParticleOptions(new Vector3f(0.24F, 0.05F, 0.34F), 0.7F);

  private static final EntityDataAccessor<Byte> VISUAL_VARIANT =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.BYTE);
  private static final EntityDataAccessor<Byte> GAMEPLAY_SOURCE =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.BYTE);
  private static final EntityDataAccessor<Integer> GROWTH_REMAINING =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Vector3f> VISUAL_DIRECTION =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.VECTOR3);
  private static final EntityDataAccessor<Long> PREPARATION_EPOCH =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.LONG);
  private static final EntityDataAccessor<Vector3f> ORBIT_START =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.VECTOR3);
  private static final EntityDataAccessor<Vector3f> ORBIT_TANGENT =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.VECTOR3);
  private static final EntityDataAccessor<Vector3f> ORBIT_END =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.VECTOR3);
  private static final EntityDataAccessor<Vector3f> ORBIT_ENTRY_VELOCITY =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.VECTOR3);
  private static final EntityDataAccessor<Boolean> LAUNCHED =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Long> STORM_RELEASE_EPOCH =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.LONG);
  private static final EntityDataAccessor<Float> STORM_RELEASE_SCALE =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Vector3f> STORM_RELEASE_OFFSET =
      SynchedEntityData.defineId(EntropyIcicleEntity.class, EntityDataSerializers.VECTOR3);

  private Vec3 launchPosition;
  private Vec3 launchDirection = new Vec3(0.0, 0.0, 1.0);
  private boolean hasLaunched = true;
  private int flightTicks;
  private boolean clientPreparing;
  private boolean clientVisualInitialized;
  private double clientPreparationAge;
  private double previousClientPreparationAge;
  private Vec3 previousClientDirection;
  private Vec3 clientDirection;
  private Vec3 previousClientAim;
  private Vec3 clientAim;
  private Vec3 lastClientPreparationPosition;
  private Vec3 flightVisualOffset = Vec3.ZERO;
  private int flightVisualTicks = 3;

  public EntropyIcicleEntity(EntityType<? extends AbstractArrow> entityType, Level level) {
    super(entityType, level);
    configureProjectile();
  }

  private EntropyIcicleEntity(
      ServerLevel level, LivingEntity owner, Vec3 spawnPosition, GameplaySource gameplaySource) {
    super(
        EIDEntities.ENTROPY_ICICLE.get(),
        owner,
        level,
        new ItemStack(gameplaySource.visualVariant().item()),
        null);
    configureProjectile();
    this.setPos(spawnPosition);
    this.launchPosition = spawnPosition;
    this.hasLaunched = false;
    this.entityData.set(LAUNCHED, false);
    this.entityData.set(VISUAL_VARIANT, gameplaySource.visualVariant().serializedId());
    this.entityData.set(GAMEPLAY_SOURCE, gameplaySource.serializedId());
    this.entityData.set(GROWTH_REMAINING, MAX_GROWTH_TICKS);
  }

  public static boolean spawn(
      ServerLevel level, LivingEntity owner, Vec3 spawnPosition, GameplaySource gameplaySource) {
    if (level == null
        || owner == null
        || gameplaySource == null
        || owner.level() != level
        || !owner.isAlive()
        || owner.isRemoved()
        || owner.isSpectator()
        || !isFinitePosition(spawnPosition)) {
      return false;
    }

    EntropyIcicleEntity projectile =
        new EntropyIcicleEntity(level, owner, spawnPosition, gameplaySource);
    if (!level.addFreshEntity(projectile)) {
      return false;
    }
    EIDSoundscapes.playIcicleGeneration(
        level, spawnPosition, gameplaySource.visualVariant() == VisualVariant.CHAOS);
    return true;
  }

  /** Uses the existing preparation window; the server's launch and damage are never delayed. */
  public static boolean spawnFromOrbit(
      ServerLevel level,
      Player owner,
      OrbitingEntropyIcicleItemDisplayEntity display,
      GameplaySource gameplaySource) {
    Vec3 start = display.orbitPosition(owner, 0.0F);
    if (!owner.isAlive()
        || owner.isRemoved()
        || owner.isSpectator()
        || display.isRemoved()
        || display.level() != level
        || !isFinitePosition(start)) {
      return false;
    }
    EntropyIcicleEntity projectile = new EntropyIcicleEntity(level, owner, start, gameplaySource);
    Vec3 localStart = start.subtract(owner.position());
    Vec3 tangent = display.orbitTangent(0.0F);
    double clearance = Math.clamp(owner.getScale(), 0.5F, 3.0F);
    projectile.entityData.set(PREPARATION_EPOCH, level.getGameTime());
    projectile.entityData.set(ORBIT_START, vector(localStart));
    projectile.entityData.set(ORBIT_TANGENT, vector(tangent.scale(clearance)));
    projectile.entityData.set(ORBIT_ENTRY_VELOCITY, vector(display.orbitVelocity(owner, 0.0F)));
    projectile.entityData.set(
        ORBIT_END, vector(localStart.add(owner.getLookAngle().scale(1.8 * clearance))));
    projectile.setLaunchDirection(tangent);
    if (!level.addFreshEntity(projectile)) {
      return false;
    }
    display.beginRefill();
    EIDSoundscapes.playIcicleGeneration(
        level, start, gameplaySource.visualVariant() == VisualVariant.CHAOS);
    return true;
  }

  /**
   * Keeps the displayed crystal's position, tangent and variant, without another aim/charge phase.
   */
  public static boolean releaseFromStormOrbit(
      ServerLevel level, ServerPlayer owner, OrbitingEntropyIcicleItemDisplayEntity display) {
    Vec3 start = display.orbitPosition(owner, 0.0F);
    Vec3 tangent = normalizeDirection(display.orbitTangent(0.0F));
    float refillScale = display.refillScale(0.0F);
    if (owner.level() != level
        || !owner.isAlive()
        || owner.isRemoved()
        || owner.isSpectator()
        || display.isRemoved()
        || display.level() != level
        || tangent == null
        || !isFinitePosition(start)
        || refillScale <= 0.001F) {
      // Empty refill slots do not create extra, previously invisible projectiles.
      return false;
    }
    GameplaySource source =
        display.getDisplayItem().is(EIDItems.ENTROPY_CHAOS_ICICLE.get())
            ? GameplaySource.STORM_CHAOS
            : GameplaySource.STORM;
    EntropyIcicleEntity projectile = new EntropyIcicleEntity(level, owner, start, source);
    projectile.entityData.set(GROWTH_REMAINING, 0);
    projectile.entityData.set(LAUNCHED, true);
    projectile.hasLaunched = true;
    projectile.entityData.set(STORM_RELEASE_EPOCH, level.getGameTime());
    projectile.entityData.set(
        STORM_RELEASE_SCALE,
        OrbitingEntropyIcicleItemDisplayEntity.MODEL_SCALE
            * DragonVisualScale.SCALE_AT_GROWTH_70
            * display.refillScale(-1.0F));
    // Match both orbit phase and owner movement from the display's previous render pose.
    Vec3 previousOwnerPosition = new Vec3(owner.xOld, owner.yOld, owner.zOld);
    Vec3 previousDisplayPosition =
        display.orbitPosition(owner, -1.0F).add(previousOwnerPosition.subtract(owner.position()));
    projectile.entityData.set(
        STORM_RELEASE_OFFSET, vector(previousDisplayPosition.subtract(start)));
    projectile.setLaunchDirection(tangent);
    projectile.shoot(tangent.x, tangent.y, tangent.z, SPEED, 0.0F);
    if (!level.addFreshEntity(projectile)) {
      return false;
    }
    display.discard();
    return true;
  }

  private void configureProjectile() {
    this.pickup = Pickup.DISALLOWED;
  }

  @Override
  public void setOwner(Entity owner) {
    super.setOwner(owner);
    this.pickup = Pickup.DISALLOWED;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(VISUAL_VARIANT, VisualVariant.NORMAL.serializedId());
    builder.define(GAMEPLAY_SOURCE, GameplaySource.STORM.serializedId());
    builder.define(GROWTH_REMAINING, 0);
    builder.define(VISUAL_DIRECTION, new Vector3f(0.0F, 0.0F, 1.0F));
    builder.define(PREPARATION_EPOCH, -1L);
    builder.define(ORBIT_START, new Vector3f());
    builder.define(ORBIT_TANGENT, new Vector3f());
    builder.define(ORBIT_END, new Vector3f());
    builder.define(ORBIT_ENTRY_VELOCITY, new Vector3f());
    builder.define(LAUNCHED, true);
    builder.define(STORM_RELEASE_EPOCH, -1L);
    builder.define(STORM_RELEASE_SCALE, 1.0F);
    builder.define(STORM_RELEASE_OFFSET, new Vector3f());
  }

  @Override
  public void tick() {
    if (!(this.level() instanceof ServerLevel serverLevel)) {
      tickClientMotion();
      return;
    }

    LivingEntity owner = getValidOwner();
    if (owner == null) {
      finish(false);
      return;
    }

    int growthRemaining = this.entityData.get(GROWTH_REMAINING);
    if (growthRemaining > 0) {
      if (isOrbitHandoff()) {
        if (!owner.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)) {
          finish(false);
          return;
        }
        // Count actual preparation updates, independent of which tick the entity was added in.
        this.setPos(
            preparationPosition(
                owner,
                MAX_GROWTH_TICKS - growthRemaining + 1,
                owner.position(),
                this.launchDirection));
      }
      this.flightTicks = 0;
      Vec3 visualDirection = resolveLaunchDirection(owner);
      if (visualDirection != null) {
        setLaunchDirection(visualDirection);
      }
      if ((this.tickCount & 1) == 0
          && this.random.nextFloat()
              < DragonVisualScale.icicleGrowthParticleDensityMultiplier(owner)) {
        spawnGrowthParticles(serverLevel);
      }
      this.entityData.set(GROWTH_REMAINING, growthRemaining - 1);
      this.baseTick();
      return;
    }

    if (!this.hasLaunched && !launch(serverLevel, owner)) {
      finish(false);
      return;
    }
    if (this.hasLaunched && normalizeDirection(this.getDeltaMovement()) == null) {
      finish(false);
      return;
    }
    double maxDistance = isStormRelease() ? STORM_RELEASE_DISTANCE : MAX_DISTANCE;
    if (!isFinitePosition(this.launchPosition)
        || !isFinitePosition(this.position())
        || this.position().distanceToSqr(this.launchPosition) > maxDistance * maxDistance) {
      finish(true);
      return;
    }
    spawnTrailParticles(serverLevel);
    super.tick();
    if (this.isRemoved()) {
      return;
    }
    if (this.inGround) {
      finish(true);
      return;
    }
    if (this.hasLaunched && ++this.flightTicks >= MAX_FLIGHT_TICKS) {
      finish(true);
    }
  }

  private boolean launch(ServerLevel level, LivingEntity owner) {
    Vec3 direction = resolveLaunchDirection(owner);
    if (direction == null) {
      return false;
    }
    setLaunchDirection(direction);
    this.launchPosition = this.position();
    this.hasLaunched = true;
    this.entityData.set(LAUNCHED, true);
    this.flightTicks = 0;
    this.shoot(direction.x, direction.y, direction.z, SPEED, 0.0F);
    EIDSoundscapes.playIcicleShoot(
        level,
        this.position(),
        getVisualVariant() == VisualVariant.CHAOS,
        0.95F + level.random.nextFloat() * 0.1F);
    return true;
  }

  private Vec3 resolveLaunchDirection(LivingEntity owner) {
    if (owner instanceof Player player) {
      Vec3 targetPosition = getTargetedEntityOrBlockPosition(player, TARGETING_DISTANCE);
      Vec3 targetedDirection =
          targetPosition == null
              ? null
              : normalizeDirection(targetPosition.subtract(this.position()));
      if (targetedDirection != null) {
        return targetedDirection;
      }
    }

    Vec3 currentLookDirection = normalizeDirection(owner.getLookAngle());
    return currentLookDirection != null
        ? currentLookDirection
        : normalizeDirection(this.launchDirection);
  }

  private Vec3 getTargetedEntityOrBlockPosition(Player player, double maxDistance) {
    Vec3 eyePosition = player.getEyePosition();
    Vec3 viewDirection = normalizeDirection(player.getLookAngle());
    if (!isFinitePosition(eyePosition) || viewDirection == null) {
      return null;
    }

    Vec3 fullRay = viewDirection.scale(maxDistance);
    Vec3 rayEnd = eyePosition.add(fullRay);
    HitResult blockHit =
        player
            .level()
            .clip(
                new ClipContext(
                    eyePosition,
                    rayEnd,
                    ClipContext.Block.OUTLINE,
                    ClipContext.Fluid.NONE,
                    player));
    Vec3 visibleRayEnd =
        blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : rayEnd;

    AABB searchBox = player.getBoundingBox().expandTowards(fullRay).inflate(1.0);
    EntityHitResult entityHit =
        ProjectileUtil.getEntityHitResult(
            player,
            eyePosition,
            visibleRayEnd,
            searchBox,
            entity ->
                entity instanceof LivingEntity livingEntity
                    && livingEntity.isAlive()
                    && !livingEntity.isRemoved()
                    && !livingEntity.isSpectator()
                    && livingEntity.canBeHitByProjectile(),
            eyePosition.distanceToSqr(visibleRayEnd));
    return entityHit == null ? visibleRayEnd : entityHit.getLocation();
  }

  @Override
  protected boolean canHitEntity(Entity target) {
    return super.canHitEntity(target)
        && target != this.getOwner()
        && !target.isSpectator()
        && target instanceof LivingEntity livingTarget
        && livingTarget.isAlive()
        && !livingTarget.isRemoved()
        && (!isStormRelease()
            || (getOwner() instanceof ServerPlayer caster
                && EntropyIceStormService.isValidEnemyTarget(caster, livingTarget)));
  }

  @Override
  protected void onHitEntity(@NotNull EntityHitResult result) {
    if (!(this.level() instanceof ServerLevel serverLevel)) {
      return;
    }
    Entity owner = this.getOwner();
    if (!(result.getEntity() instanceof LivingEntity target)
        || target == owner
        || !target.isAlive()
        || target.isRemoved()
        || target.isSpectator()
        || (isStormRelease()
            && (!(owner instanceof ServerPlayer caster)
                || !EntropyIceStormService.isValidEnemyTarget(caster, target)))
        || (owner instanceof Player playerOwner
            && target instanceof Player targetPlayer
            && !playerOwner.canHarmPlayer(targetPlayer))) {
      finish(false);
      return;
    }

    float damage = calculateDamage(target);
    try {
      if (Float.isFinite(damage) && damage > 0.0F) {
        GameplaySource source = getGameplaySource();
        // Chaos storm shots share a damage type with condensation, but only storm damage scales.
        if (source == GameplaySource.STORM || source == GameplaySource.STORM_CHAOS) {
          damage =
              (float)
                  Math.min(
                      damage * EntropyIceStormService.DAMAGE_MULTIPLIER, (double) Float.MAX_VALUE);
        }
        Holder<DamageType> damageType =
            serverLevel
                .registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(source.damageType());
        target.hurt(new DamageSource(damageType, this, owner), damage);
      }
    } finally {
      finish(true);
    }
  }

  @Override
  protected void onHitBlock(@NotNull BlockHitResult result) {
    if (this.level() instanceof ServerLevel serverLevel) {
      var blockState = serverLevel.getBlockState(result.getBlockPos());
      try {
        blockState.onProjectileHit(serverLevel, blockState, result, this);
      } finally {
        finish(true);
      }
    }
  }

  @Override
  public void playerTouch(@NotNull Player player) {
    // Condensed icicles are never recoverable projectiles.
  }

  @Override
  public void addAdditionalSaveData(@NotNull CompoundTag tag) {
    super.addAdditionalSaveData(tag);
    tag.putString(VISUAL_VARIANT_TAG, getVisualVariant().name());
    tag.putString(GAMEPLAY_SOURCE_TAG, getGameplaySource().name());
    tag.putInt(GROWTH_REMAINING_TAG, this.entityData.get(GROWTH_REMAINING));
    tag.putDouble(DIRECTION_X_TAG, this.launchDirection.x);
    tag.putDouble(DIRECTION_Y_TAG, this.launchDirection.y);
    tag.putDouble(DIRECTION_Z_TAG, this.launchDirection.z);
    if (this.launchPosition != null) {
      tag.putDouble(LAUNCH_X_TAG, this.launchPosition.x);
      tag.putDouble(LAUNCH_Y_TAG, this.launchPosition.y);
      tag.putDouble(LAUNCH_Z_TAG, this.launchPosition.z);
    }
    tag.putBoolean(HAS_LAUNCHED_TAG, this.hasLaunched);
    tag.putInt(FLIGHT_TICKS_TAG, Math.clamp(this.flightTicks, 0, MAX_FLIGHT_TICKS));
    if (isStormRelease()) {
      tag.putFloat(STORM_RELEASE_TAG, this.entityData.get(STORM_RELEASE_SCALE));
    }
    if (isOrbitHandoff() && !this.hasLaunched) {
      CompoundTag orbit = new CompoundTag();
      writeVector(orbit, "Start", this.entityData.get(ORBIT_START));
      writeVector(orbit, "Tangent", this.entityData.get(ORBIT_TANGENT));
      writeVector(orbit, "EntryVelocity", this.entityData.get(ORBIT_ENTRY_VELOCITY));
      writeVector(orbit, "End", this.entityData.get(ORBIT_END));
      tag.put(ORBIT_HANDOFF_TAG, orbit);
    }
  }

  @Override
  public void readAdditionalSaveData(@NotNull CompoundTag tag) {
    super.readAdditionalSaveData(tag);
    GameplaySource gameplaySource = readGameplaySource(tag);
    VisualVariant visualVariant = readVisualVariant(tag);
    if (visualVariant != gameplaySource.visualVariant()) {
      visualVariant = gameplaySource.visualVariant();
    }
    this.entityData.set(GAMEPLAY_SOURCE, gameplaySource.serializedId());
    this.entityData.set(VISUAL_VARIANT, visualVariant.serializedId());

    int growthRemaining =
        tag.contains(GROWTH_REMAINING_TAG, Tag.TAG_ANY_NUMERIC)
            ? Math.clamp(tag.getInt(GROWTH_REMAINING_TAG), 0, MAX_GROWTH_TICKS)
            : 0;
    this.launchDirection = readDirection(tag);
    syncVisualDirection();
    this.launchPosition = readLaunchPosition(tag);
    this.hasLaunched =
        tag.contains(HAS_LAUNCHED_TAG, Tag.TAG_BYTE) ? tag.getBoolean(HAS_LAUNCHED_TAG) : true;
    this.entityData.set(LAUNCHED, this.hasLaunched);
    this.flightTicks =
        this.hasLaunched && tag.contains(FLIGHT_TICKS_TAG, Tag.TAG_ANY_NUMERIC)
            ? Math.clamp(tag.getInt(FLIGHT_TICKS_TAG), 0, MAX_FLIGHT_TICKS)
            : 0;
    this.entityData.set(GROWTH_REMAINING, this.hasLaunched ? 0 : growthRemaining);
    this.entityData.set(STORM_RELEASE_EPOCH, -1L);
    this.entityData.set(STORM_RELEASE_OFFSET, new Vector3f());
    if (this.hasLaunched && tag.contains(STORM_RELEASE_TAG, Tag.TAG_ANY_NUMERIC)) {
      float releaseScale = tag.getFloat(STORM_RELEASE_TAG);
      if (Float.isFinite(releaseScale) && releaseScale >= 0.0F) {
        this.entityData.set(STORM_RELEASE_SCALE, releaseScale);
        this.entityData.set(
            STORM_RELEASE_EPOCH, Math.max(0L, level().getGameTime() - this.flightTicks));
      }
    }
    this.entityData.set(PREPARATION_EPOCH, -1L);
    if (!this.hasLaunched && tag.contains(ORBIT_HANDOFF_TAG, Tag.TAG_COMPOUND)) {
      CompoundTag orbit = tag.getCompound(ORBIT_HANDOFF_TAG);
      this.entityData.set(ORBIT_START, readVector(orbit, "Start"));
      this.entityData.set(ORBIT_TANGENT, readVector(orbit, "Tangent"));
      // Old saves contain only a direction/clearance vector, not a physical entry velocity.
      this.entityData.set(ORBIT_ENTRY_VELOCITY, readVector(orbit, "EntryVelocity"));
      this.entityData.set(ORBIT_END, readVector(orbit, "End"));
      this.entityData.set(
          PREPARATION_EPOCH,
          Math.max(0L, level().getGameTime() - (MAX_GROWTH_TICKS - growthRemaining)));
    }
    this.pickup = Pickup.DISALLOWED;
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

  public VisualVariant getVisualVariant() {
    return VisualVariant.fromSerializedId(this.entityData.get(VISUAL_VARIANT));
  }

  public GameplaySource getGameplaySource() {
    return GameplaySource.fromSerializedId(this.entityData.get(GAMEPLAY_SOURCE));
  }

  public boolean isGrowing() {
    return this.entityData.get(GROWTH_REMAINING) > 0;
  }

  public boolean isPreparing() {
    // Render phase and its correction are latched together in tickClientMotion. Metadata can
    // arrive between ticks; switching here immediately would expose one uncorrected flight frame.
    return this.level().isClientSide && this.clientVisualInitialized
        ? this.clientPreparing
        : !this.entityData.get(LAUNCHED);
  }

  public float getScale() {
    return getScale(0.0F);
  }

  public float getScale(float partialTick) {
    if (isStormRelease()) {
      float progress =
          (float) Math.clamp(stormReleaseAge(partialTick) / STORM_RELEASE_BLEND_TICKS, 0.0, 1.0);
      float blend = progress * progress * (3.0F - 2.0F * progress);
      return Mth.lerp(blend, this.entityData.get(STORM_RELEASE_SCALE), 1.0F);
    }
    int remaining = this.entityData.get(GROWTH_REMAINING);
    if (isOrbitHandoff() && isPreparing()) {
      // Match the orbit renderer's current scale; flight uses scale / 1.70.
      return (float)
          (1.0
              + (OrbitingEntropyIcicleItemDisplayEntity.MODEL_SCALE
                          * DragonVisualScale.SCALE_AT_GROWTH_70
                      - 1.0)
                  * (1.0 - handoffProgress(partialTick)));
    }
    if (remaining <= 0) {
      return 1.0F;
    }
    float progress =
        Math.clamp(
            1.0F - (remaining - Math.clamp(partialTick, 0.0F, 1.0F)) / MAX_GROWTH_TICKS,
            0.0F,
            1.0F);
    return 0.1F + 0.9F * progress * progress * (3.0F - 2.0F * progress);
  }

  private boolean isOrbitHandoff() {
    return this.entityData.get(PREPARATION_EPOCH) >= 0L;
  }

  private boolean isStormRelease() {
    return this.entityData.get(STORM_RELEASE_EPOCH) >= 0L;
  }

  private double stormReleaseAge(float partialTick) {
    return Math.max(
        0.0,
        level().getGameTime()
            - this.entityData.get(STORM_RELEASE_EPOCH)
            + Math.clamp(partialTick, 0.0F, 1.0F)
            - 1.0);
  }

  private double handoffProgress(float partialTick) {
    double progress = preparationRenderAge(partialTick) / MAX_GROWTH_TICKS;
    return progress * progress * (3.0 - 2.0 * progress);
  }

  private Vec3 preparationPosition(LivingEntity owner, double age, Vec3 center, Vec3 aim) {
    Vec3 ownerVelocity = owner.position().subtract(new Vec3(owner.xOld, owner.yOld, owner.zOld));
    Vec3 relativeExitVelocity = aim.scale(SPEED).subtract(ownerVelocity);
    return center.add(
        EntropyIciclePreparationMotion.position(
            vec(this.entityData.get(ORBIT_START)),
            vec(this.entityData.get(ORBIT_END)),
            vec(this.entityData.get(ORBIT_ENTRY_VELOCITY)),
            relativeExitVelocity,
            age,
            MAX_GROWTH_TICKS));
  }

  private double preparationRenderAge(float partialTick) {
    if (this.level().isClientSide && this.clientPreparing) {
      return Mth.lerp(
          Math.clamp(partialTick, 0.0F, 1.0F),
          this.previousClientPreparationAge,
          this.clientPreparationAge);
    }
    return Math.clamp(
        MAX_GROWTH_TICKS - this.entityData.get(GROWTH_REMAINING) - 1.0 + partialTick,
        0.0,
        MAX_GROWTH_TICKS);
  }

  private void tickClientMotion() {
    Vec3 direction = getVisualDirection();
    this.previousClientAim = this.clientAim == null ? direction : this.clientAim;
    this.clientAim = direction;
    if (!this.entityData.get(LAUNCHED)) {
      double syncedAge = MAX_GROWTH_TICKS - this.entityData.get(GROWTH_REMAINING);
      if (!this.clientPreparing) {
        this.clientPreparationAge = syncedAge;
        this.previousClientPreparationAge = Math.max(0.0, syncedAge - 1.0);
      } else {
        this.previousClientPreparationAge = this.clientPreparationAge;
        this.clientPreparationAge =
            Math.min(MAX_GROWTH_TICKS, Math.max(syncedAge, this.clientPreparationAge + 1.0));
      }
      this.clientPreparing = true;
      LivingEntity owner = getValidOwner();
      if (owner != null && isOrbitHandoff()) {
        this.lastClientPreparationPosition =
            preparationPosition(owner, this.clientPreparationAge, owner.position(), direction);
        this.setPos(this.lastClientPreparationPosition);
        direction =
            EntropyIciclePreparationMotion.direction(
                vec(this.entityData.get(ORBIT_TANGENT)), direction, handoffProgress(1.0F));
      }
      this.baseTick();
    } else {
      if (this.clientPreparing && isOrbitHandoff() && this.lastClientPreparationPosition != null) {
        // Keep normal motion/position packets: they can precede LAUNCHED metadata in the same tick.
        Vec3 correction = this.lastClientPreparationPosition.subtract(this.position());
        this.flightVisualOffset = correction.lengthSqr() <= 64.0 ? correction : Vec3.ZERO;
        this.flightVisualTicks = 0;
      } else {
        this.flightVisualTicks = Math.min(3, this.flightVisualTicks + 1);
      }
      this.clientPreparing = false;
      super.tick();
    }
    this.previousClientDirection = this.clientDirection == null ? direction : this.clientDirection;
    this.clientDirection = direction;
    this.clientVisualInitialized = true;
  }

  /** Presentation correction only; network motion, collision and launch remain authoritative. */
  public Vec3 getRenderOffset(float partialTick) {
    if (isStormRelease()) {
      double progress = Math.clamp(stormReleaseAge(partialTick) / 3.0, 0.0, 1.0);
      return vec(this.entityData.get(STORM_RELEASE_OFFSET))
          .scale(1.0 - progress * progress * (3.0 - 2.0 * progress));
    }
    if (isOrbitHandoff() && isPreparing()) {
      LivingEntity owner = getValidOwner();
      if (owner != null) {
        Vec3 center =
            new Vec3(
                Mth.lerp(partialTick, owner.xOld, owner.getX()),
                Mth.lerp(partialTick, owner.yOld, owner.getY()),
                Mth.lerp(partialTick, owner.zOld, owner.getZ()));
        Vec3 aim =
            this.clientAim == null || this.previousClientAim == null
                ? getVisualDirection()
                : EntropyIciclePreparationMotion.direction(
                    this.previousClientAim, this.clientAim, partialTick);
        Vec3 position = preparationPosition(owner, preparationRenderAge(partialTick), center, aim);
        return position.subtract(
            new Vec3(
                Mth.lerp(partialTick, this.xOld, this.getX()),
                Mth.lerp(partialTick, this.yOld, this.getY()),
                Mth.lerp(partialTick, this.zOld, this.getZ())));
      }
    }
    double progress = Math.clamp((this.flightVisualTicks + partialTick) / 3.0, 0.0, 1.0);
    return this.flightVisualOffset.scale(1.0 - progress * progress * (3.0 - 2.0 * progress));
  }

  public Vec3 getVisualDirection(float partialTick) {
    return this.clientDirection == null || this.previousClientDirection == null
        ? getVisualDirection()
        : EntropyIciclePreparationMotion.direction(
            this.previousClientDirection, this.clientDirection, partialTick);
  }

  private static Vector3f vector(Vec3 value) {
    return new Vector3f((float) value.x, (float) value.y, (float) value.z);
  }

  private static Vec3 vec(Vector3f value) {
    return new Vec3(value.x, value.y, value.z);
  }

  private static void writeVector(CompoundTag tag, String key, Vector3f value) {
    tag.putFloat(key + "X", value.x);
    tag.putFloat(key + "Y", value.y);
    tag.putFloat(key + "Z", value.z);
  }

  private static Vector3f readVector(CompoundTag tag, String key) {
    float x = tag.getFloat(key + "X");
    float y = tag.getFloat(key + "Y");
    float z = tag.getFloat(key + "Z");
    return Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z)
        ? new Vector3f(x, y, z)
        : new Vector3f();
  }

  public Vec3 getVisualDirection() {
    Vector3f direction = this.entityData.get(VISUAL_DIRECTION);
    Vec3 normalized = normalizeDirection(new Vec3(direction.x, direction.y, direction.z));
    if (normalized != null) {
      return normalized;
    }
    Vec3 movementDirection = normalizeDirection(this.getDeltaMovement());
    return movementDirection == null ? new Vec3(0.0, 0.0, 1.0) : movementDirection;
  }

  public float getRenderingRotation() {
    return getRenderingRotation(0.0F);
  }

  /** Pure presentation time: repeated render passes cannot accelerate the projectile. */
  public float getRenderingRotation(float partialTick) {
    return ((this.tickCount + Math.clamp(partialTick, 0.0F, 1.0F)) * 2.5F) % 360.0F;
  }

  private LivingEntity getValidOwner() {
    Entity owner = this.getOwner();
    if (owner instanceof LivingEntity livingOwner
        && livingOwner.isAlive()
        && !livingOwner.isRemoved()
        && !livingOwner.isSpectator()
        && livingOwner.level() == this.level()) {
      return livingOwner;
    }
    return null;
  }

  private float calculateDamage(LivingEntity target) {
    if (getVisualVariant() != VisualVariant.CHAOS) {
      return NORMAL_DAMAGE;
    }
    float maxHealth = target.getMaxHealth();
    if (!Float.isFinite(maxHealth) || maxHealth <= 0.0F) {
      return NORMAL_DAMAGE;
    }
    double damage = (double) maxHealth * CHAOS_MAX_HEALTH_FRACTION;
    return Double.isFinite(damage)
        ? (float) Math.max(NORMAL_DAMAGE, Math.min(damage, (double) Float.MAX_VALUE))
        : NORMAL_DAMAGE;
  }

  private void spawnGrowthParticles(ServerLevel level) {
    boolean chaos = getVisualVariant() == VisualVariant.CHAOS;
    int dustCount = chaos || (this.tickCount & 3) != 0 ? 1 : 2;
    level.sendParticles(
        particleDust(), this.getX(), this.getY(), this.getZ(), dustCount, 0.2, 0.2, 0.2, 0.0);
    if (chaos || (this.tickCount & 3) == 0) {
      level.sendParticles(
          secondaryParticle(), this.getX(), this.getY(), this.getZ(), 1, 0.18, 0.18, 0.18, 0.01);
    }
  }

  private void spawnTrailParticles(ServerLevel level) {
    boolean chaos = getVisualVariant() == VisualVariant.CHAOS;
    int dustCount = chaos || (this.tickCount & 1) != 0 ? 1 : 2;
    level.sendParticles(
        particleDust(), this.getX(), this.getY(), this.getZ(), dustCount, 0.05, 0.05, 0.05, 0.0);
    int secondaryInterval = chaos ? 2 : 4;
    if (this.tickCount % secondaryInterval == 0) {
      level.sendParticles(
          secondaryParticle(), this.getX(), this.getY(), this.getZ(), 1, 0.04, 0.04, 0.04, 0.0);
    }
  }

  private ParticleOptions particleDust() {
    return getVisualVariant() == VisualVariant.CHAOS ? CHAOS_DUST : NORMAL_DUST;
  }

  private ParticleOptions secondaryParticle() {
    return getVisualVariant() == VisualVariant.CHAOS
        ? ParticleTypes.PORTAL
        : ParticleTypes.SNOWFLAKE;
  }

  private void finish(boolean showImpact) {
    if (!(this.level() instanceof ServerLevel serverLevel) || this.isRemoved()) {
      return;
    }
    try {
      if (showImpact) {
        boolean chaos = getVisualVariant() == VisualVariant.CHAOS;
        EIDSoundscapes.playIcicleHit(serverLevel, this.position(), chaos);
        serverLevel.sendParticles(
            particleDust(),
            this.getX(),
            this.getY(),
            this.getZ(),
            chaos ? 12 : 16,
            0.3,
            0.3,
            0.3,
            0.04);
        serverLevel.sendParticles(
            secondaryParticle(),
            this.getX(),
            this.getY(),
            this.getZ(),
            chaos ? 8 : 4,
            0.3,
            0.3,
            0.3,
            0.05);
      }
    } finally {
      this.discard();
    }
  }

  private Vec3 readDirection(CompoundTag tag) {
    if (hasNumericVector(tag, DIRECTION_X_TAG, DIRECTION_Y_TAG, DIRECTION_Z_TAG)) {
      Vec3 direction =
          new Vec3(
              tag.getDouble(DIRECTION_X_TAG),
              tag.getDouble(DIRECTION_Y_TAG),
              tag.getDouble(DIRECTION_Z_TAG));
      Vec3 normalized = normalizeDirection(direction);
      if (normalized != null) {
        return normalized;
      }
    }
    Vec3 movementDirection = normalizeDirection(this.getDeltaMovement());
    return movementDirection == null ? new Vec3(0.0, 0.0, 1.0) : movementDirection;
  }

  private Vec3 readLaunchPosition(CompoundTag tag) {
    if (hasNumericVector(tag, LAUNCH_X_TAG, LAUNCH_Y_TAG, LAUNCH_Z_TAG)) {
      Vec3 savedPosition =
          new Vec3(
              tag.getDouble(LAUNCH_X_TAG),
              tag.getDouble(LAUNCH_Y_TAG),
              tag.getDouble(LAUNCH_Z_TAG));
      if (isFinitePosition(savedPosition)) {
        return savedPosition;
      }
    }
    return this.position();
  }

  private void setLaunchDirection(Vec3 direction) {
    Vec3 normalized = normalizeDirection(direction);
    if (normalized == null) {
      return;
    }
    this.launchDirection = normalized;
    syncVisualDirection();
  }

  private void syncVisualDirection() {
    this.entityData.set(
        VISUAL_DIRECTION,
        new Vector3f(
            (float) this.launchDirection.x,
            (float) this.launchDirection.y,
            (float) this.launchDirection.z));
  }

  private static boolean hasNumericVector(CompoundTag tag, String xKey, String yKey, String zKey) {
    return tag.contains(xKey, Tag.TAG_ANY_NUMERIC)
        && tag.contains(yKey, Tag.TAG_ANY_NUMERIC)
        && tag.contains(zKey, Tag.TAG_ANY_NUMERIC);
  }

  private static Vec3 normalizeDirection(Vec3 direction) {
    if (!isFinitePosition(direction)) {
      return null;
    }
    double lengthSqr = direction.lengthSqr();
    if (!Double.isFinite(lengthSqr) || lengthSqr <= MIN_DIRECTION_LENGTH_SQR) {
      return null;
    }
    Vec3 normalized = direction.normalize();
    return isFinitePosition(normalized) ? normalized : null;
  }

  private static boolean isFinitePosition(Vec3 position) {
    return position != null
        && Double.isFinite(position.x)
        && Double.isFinite(position.y)
        && Double.isFinite(position.z);
  }

  private static VisualVariant readVisualVariant(CompoundTag tag) {
    if (tag.contains(VISUAL_VARIANT_TAG, Tag.TAG_STRING)) {
      try {
        return VisualVariant.valueOf(tag.getString(VISUAL_VARIANT_TAG));
      } catch (IllegalArgumentException ignored) {
        // Use the safe default below.
      }
    }
    return VisualVariant.NORMAL;
  }

  private static GameplaySource readGameplaySource(CompoundTag tag) {
    if (tag.contains(GAMEPLAY_SOURCE_TAG, Tag.TAG_STRING)) {
      try {
        return GameplaySource.valueOf(tag.getString(GAMEPLAY_SOURCE_TAG));
      } catch (IllegalArgumentException ignored) {
        // Use the legacy-compatible safe default below.
      }
    }
    return GameplaySource.STORM;
  }

  public enum VisualVariant {
    NORMAL,
    CHAOS;

    private byte serializedId() {
      return (byte) ordinal();
    }

    private static VisualVariant fromSerializedId(byte id) {
      return id >= 0 && id < values().length ? values()[id] : NORMAL;
    }

    private net.minecraft.world.item.Item item() {
      return this == CHAOS ? EIDItems.ENTROPY_CHAOS_ICICLE.get() : EIDItems.ENTROPY_ICICLE.get();
    }
  }

  public enum GameplaySource {
    CONDENSATION_NORMAL(VisualVariant.NORMAL, EIDDamageTypes.ENTROPY_ICICLE_CONDENSATION_NORMAL),
    CONDENSATION_CHAOS(VisualVariant.CHAOS, EIDDamageTypes.ENTROPY_ICICLE_CONDENSATION_CHAOS),
    STORM(VisualVariant.NORMAL, EIDDamageTypes.ENTROPY_ICE_STORM),
    STORM_CHAOS(VisualVariant.CHAOS, EIDDamageTypes.ENTROPY_ICICLE_CONDENSATION_CHAOS);

    private final VisualVariant visualVariant;
    private final net.minecraft.resources.ResourceKey<DamageType> damageType;

    GameplaySource(
        VisualVariant visualVariant, net.minecraft.resources.ResourceKey<DamageType> damageType) {
      this.visualVariant = visualVariant;
      this.damageType = damageType;
    }

    private byte serializedId() {
      return (byte) ordinal();
    }

    private VisualVariant visualVariant() {
      return visualVariant;
    }

    private net.minecraft.resources.ResourceKey<DamageType> damageType() {
      return damageType;
    }

    private static GameplaySource fromSerializedId(byte id) {
      return id >= 0 && id < values().length ? values()[id] : STORM;
    }
  }
}
