package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MovementData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.targeting.TargetingMode;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.compat.DragonSurvivalTargetingCompat;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyAreaDragonProjectionEntity;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyLivingProjectionEntity;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Server-authoritative controller and immutable state codec for entropy-ice areas. */
public final class EntropyIceAreaService {
  private static final int LEVEL_COUNT = 4;
  private static final int BAND_COUNT = 3;
  private static final int REDUCTION_SCAN_INTERVAL_TICKS = 4;
  private static final int INCREASE_SCAN_INTERVAL_TICKS = 2;
  private static final int ACCELERATION_PROJECTION_INTERVAL_TICKS = 6;
  private static final int TARGET_EFFECT_DURATION_TICKS = 15;
  private static final int DAMAGE_INTERVAL_TICKS = 32;
  private static final float DAMAGE_INTERVAL_SECONDS = DAMAGE_INTERVAL_TICKS / 20.0F;
  private static final float REDUCTION_PROJECTION_DAMAGE_MULTIPLIER = 0.375F;
  private static final int STACK_INTERVAL_TICKS = 100;
  private static final int PARTICLE_INTERVAL_TICKS = 5;
  private static final int COLORED_PARTICLE_COUNT = 24;
  private static final int BOUNDARY_PARTICLE_COUNT = 36;
  private static final int FROST_PARTICLE_COUNT = 12;
  private static final int ACCENT_PARTICLE_COUNT = 6;
  private static final double ENTROPY_GAIN = 5.0;
  private static final double[] BASE_RADIUS = {8.0, 12.0, 16.0, 20.0};
  private static final int[] DURATION_TICKS = {200, 400, 600, 800};
  private static final double[] BASE_DAMAGE = {5.0, 10.0, 20.0, 40.0};
  private static final double[] BASE_SPEED = {0.15, 0.30, 0.45, 0.60};
  private static final double[] BASE_ARMOR = {2.0, 4.0, 6.0, 8.0};
  private static final double INCREASE_ARMOR_MULTIPLIER = 2.0;
  private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));
  private static final List<AreaEffectProfile> REDUCTION_TARGET_PROFILES =
      buildTargetProfiles(Mode.REDUCTION);
  private static final List<AreaEffectProfile> INCREASE_TARGET_PROFILES =
      buildTargetProfiles(Mode.INCREASE);

  private EntropyIceAreaService() {}

  /** Starts one fresh area from the server-side state at channel completion. */
  public static void start(ServerPlayer caster, int abilityAmplifier) {
    if (!isValidCaster(caster)) {
      return;
    }

    double entropySnapshot = EntropyAttachmentHandler.getEntropy(caster);
    AreaEffectProfile profile = profile(abilityAmplifier, entropySnapshot);
    Mode mode = caster.isShiftKeyDown() ? Mode.INCREASE : Mode.REDUCTION;

    stop(caster);
    EntropyAttachmentHandler.addEntropy(caster, ENTROPY_GAIN);
    caster.addEffect(
        new MobEffectInstance(
            controlEffect(mode),
            profile.durationTicks(),
            encodeControlAmplifier(profile),
            false,
            false,
            true));
    EIDSoundscapes.playAreaExpand(caster.serverLevel(), caster.position(), mode == Mode.INCREASE);
  }

  /**
   * Rebuilds all transient state from the synchronized control effect and advances one area tick.
   */
  public static boolean tick(Player caster, Mode mode, int encodedProfile) {
    AreaEffectProfile profile = rebuildProfile(encodedProfile);
    MobEffectInstance controller = caster.getEffect(controlEffect(mode));
    if (controller == null) {
      return false;
    }

    int elapsedTicks = elapsedTicks(profile, controller);
    if (caster.level().isClientSide) {
      // Public presentation is driven by the synced visual attachment on every tracking client.
      return true;
    }

    if (!(caster instanceof ServerPlayer serverPlayer) || !isValidCaster(serverPlayer)) {
      return false;
    }

    // A malformed old save cannot keep both modes. Normal casts remove both before adding one.
    if (mode == Mode.INCREASE && caster.hasEffect(EIDEffects.ENTROPY_REDUCTION_AREA_EFFECT)) {
      return false;
    }

    if (elapsedTicks % STACK_INTERVAL_TICKS == 0) {
      EntropyIceStackService.addStacks(caster, 1);
    }
    int scanIntervalTicks =
        mode == Mode.REDUCTION ? REDUCTION_SCAN_INTERVAL_TICKS : INCREASE_SCAN_INTERVAL_TICKS;
    if (elapsedTicks % scanIntervalTicks == 0) {
      boolean damagePulse =
          mode == Mode.REDUCTION
              && elapsedTicks >= REDUCTION_SCAN_INTERVAL_TICKS
              && (elapsedTicks - REDUCTION_SCAN_INTERVAL_TICKS) % DAMAGE_INTERVAL_TICKS == 0;
      boolean accelerationProjectionPulse =
          mode == Mode.INCREASE && elapsedTicks % ACCELERATION_PROJECTION_INTERVAL_TICKS == 0;
      scan(serverPlayer, mode, profile, damagePulse, accelerationProjectionPulse);
    }
    return true;
  }

  /** Encodes the active server control into a compact, client-only presentation state. */
  public static int createVisualState(ServerPlayer caster) {
    MobEffectInstance reduction = caster.getEffect(EIDEffects.ENTROPY_REDUCTION_AREA_EFFECT);
    if (reduction != null) {
      return 1 + (Math.max(0, reduction.getAmplifier()) << 1);
    }
    MobEffectInstance increase = caster.getEffect(EIDEffects.ENTROPY_INCREASE_AREA_EFFECT);
    return increase == null ? 0 : 2 + (Math.max(0, increase.getAmplifier()) << 1);
  }

  /** Recreates the area shell on every client that received the caster's visual attachment. */
  public static void spawnSyncedClientParticles(Player caster, int visualState) {
    if (!caster.level().isClientSide || visualState <= 0) {
      return;
    }
    int packedState = visualState - 1;
    Mode mode = (packedState & 1) == 0 ? Mode.REDUCTION : Mode.INCREASE;
    AreaEffectProfile profile = rebuildProfile(packedState >>> 1);
    int particleInterval = DragonVisualScale.particleInterval(caster, PARTICLE_INTERVAL_TICKS);
    if (caster.tickCount % particleInterval == 0) {
      spawnClientParticles(caster, mode, profile, caster.tickCount);
    }
  }

  /** Stops the caster controls only; refreshed target effects expire naturally within 15 ticks. */
  public static void stop(Player caster) {
    if (caster.level().isClientSide) {
      return;
    }
    caster.removeEffect(EIDEffects.ENTROPY_REDUCTION_AREA_EFFECT);
    caster.removeEffect(EIDEffects.ENTROPY_INCREASE_AREA_EFFECT);
  }

  public static AreaEffectProfile profile(int abilityAmplifier, double entropySnapshot) {
    return profile(
        Math.clamp(abilityAmplifier, 0, LEVEL_COUNT - 1), classifyEntropy(entropySnapshot));
  }

  public static EntropyBand classifyEntropy(double entropy) {
    double clampedEntropy = EntropyAttachmentHandler.clamp(entropy);
    if (clampedEntropy < 6.0) {
      return EntropyBand.LOW;
    }
    if (clampedEntropy < 14.0) {
      return EntropyBand.NORMAL;
    }
    return EntropyBand.HIGH;
  }

  public static int encodeControlAmplifier(AreaEffectProfile profile) {
    return profile.band().ordinal() * LEVEL_COUNT + profile.skillIndex();
  }

  public static AreaEffectProfile rebuildProfile(int encodedProfile) {
    int normalized = Math.clamp(encodedProfile, 0, LEVEL_COUNT * BAND_COUNT - 1);
    int skillIndex = normalized % LEVEL_COUNT;
    EntropyBand band = EntropyBand.values()[normalized / LEVEL_COUNT];
    return profile(skillIndex, band);
  }

  public static int targetAmplifier(Mode mode, AreaEffectProfile profile) {
    List<AreaEffectProfile> profiles = targetProfiles(mode);
    for (int index = 0; index < profiles.size(); index++) {
      AreaEffectProfile candidate = profiles.get(index);
      if (candidate.skillIndex() == profile.skillIndex() && candidate.band() == profile.band()) {
        return index;
      }
    }
    throw new IllegalArgumentException("Unknown entropy-ice area profile");
  }

  public static double timeSlowSpeedModifier(int targetAmplifier) {
    return -targetProfile(Mode.REDUCTION, targetAmplifier).reductionSpeed();
  }

  public static double timeSlowArmorModifier(int targetAmplifier) {
    return -targetProfile(Mode.REDUCTION, targetAmplifier).reductionArmor();
  }

  public static double timeAccelerationSpeedModifier(int targetAmplifier) {
    return targetProfile(Mode.INCREASE, targetAmplifier).increaseSpeed();
  }

  public static double timeAccelerationArmorModifier(int targetAmplifier) {
    return targetProfile(Mode.INCREASE, targetAmplifier).increaseArmor();
  }

  public static double timeAccelerationToughnessModifier(int targetAmplifier) {
    return timeAccelerationArmorModifier(targetAmplifier) * 0.5;
  }

  /** Client visual lookup for a synchronized target-effect amplifier. */
  public static EntropyBand targetEntropyBand(Mode mode, int targetAmplifier) {
    return targetProfile(mode, targetAmplifier).band();
  }

  public static int particlesPerEmission() {
    return COLORED_PARTICLE_COUNT
        + BOUNDARY_PARTICLE_COUNT
        + FROST_PARTICLE_COUNT
        + ACCENT_PARTICLE_COUNT;
  }

  private static AreaEffectProfile profile(int skillIndex, EntropyBand band) {
    return new AreaEffectProfile(
        skillIndex,
        band,
        BASE_RADIUS[skillIndex],
        DURATION_TICKS[skillIndex],
        BASE_DAMAGE[skillIndex] * band.reductionDamageMultiplier,
        BASE_SPEED[skillIndex],
        BASE_ARMOR[skillIndex] * band.reductionArmorMultiplier,
        BASE_SPEED[skillIndex] * band.increaseSpeedMultiplier,
        BASE_ARMOR[skillIndex] * INCREASE_ARMOR_MULTIPLIER * band.increaseArmorMultiplier);
  }

  private static int elapsedTicks(AreaEffectProfile profile, MobEffectInstance controller) {
    return Math.clamp(
        profile.durationTicks() - controller.getDuration() + 1, 1, profile.durationTicks());
  }

  private static boolean isValidCaster(ServerPlayer caster) {
    return caster.isAlive()
        && !caster.isRemoved()
        && !caster.isSpectator()
        && !ExileService.isExiled(caster)
        && PlayerUtil.playerIsEntropyIceDragon(caster);
  }

  private static void scan(
      ServerPlayer caster,
      Mode mode,
      AreaEffectProfile profile,
      boolean damagePulse,
      boolean accelerationProjectionPulse) {
    ServerLevel level = caster.serverLevel();
    Vec3 center = caster.position();
    double radius = profile.radius();
    AABB bounds =
        new AABB(
            center.x - radius,
            center.y - radius,
            center.z - radius,
            center.x + radius,
            center.y + radius,
            center.z + radius);
    if (mode == Mode.INCREASE) {
      applyTargetEffect(caster, mode, profile);
      if (accelerationProjectionPulse) {
        spawnAccelerationProjection(caster, profile);
      }
    }

    for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, bounds)) {
      if (target == caster
          || !isSpatiallyValidTarget(caster, target, center, radius)
          || !isTargetForMode(caster, target, mode)) {
        continue;
      }

      applyTargetEffect(target, mode, profile);
      if (damagePulse && mode == Mode.REDUCTION) {
        spawnReductionProjection(caster, target, profile);
      } else if (mode == Mode.INCREASE && accelerationProjectionPulse) {
        spawnAccelerationProjection(target, profile);
      }
    }
  }

  private static void spawnReductionProjection(
      ServerPlayer caster, LivingEntity target, AreaEffectProfile profile) {
    // Player debuffs keep their existing targeting rules; diving ghosts never attack players.
    if (target instanceof Player) {
      return;
    }
    ServerLevel level = caster.serverLevel();
    float strikeDamage =
        (float)
            (profile.reductionDamage()
                * DAMAGE_INTERVAL_SECONDS
                * REDUCTION_PROJECTION_DAMAGE_MULTIPLIER);
    double angle = level.random.nextDouble() * Math.PI * 2.0;
    double horizontalRadius = 2.5 + level.random.nextDouble() * 1.5;
    double verticalOffset = 4.0 + level.random.nextDouble() * 1.5;
    Vec3 start =
        target
            .position()
            .add(
                Math.cos(angle) * horizontalRadius,
                target.getBbHeight() * 0.5 + verticalOffset,
                Math.sin(angle) * horizontalRadius);
    EntropyAreaDragonProjectionEntity projection =
        EIDEntities.ENTROPY_AREA_DRAGON_PROJECTION.get().create(level);
    if (projection == null) {
      completeReductionStrike(caster, target, strikeDamage, profile.band());
      return;
    }

    projection.configure(caster, target, profile.band(), start, strikeDamage);
    if (!level.addFreshEntity(projection)) {
      completeReductionStrike(caster, target, strikeDamage, profile.band());
    }
  }

  /** Captures one stationary world-space silhouette just behind a moving accelerated target. */
  private static void spawnAccelerationProjection(LivingEntity target, AreaEffectProfile profile) {
    if (!(target.level() instanceof ServerLevel level)) {
      return;
    }

    Vec3 movement = target.getDeltaMovement();
    Vec3 knownMovement = target.getKnownMovement();
    if (knownMovement.lengthSqr() > movement.lengthSqr()) {
      movement = knownMovement;
    }
    if (target.onGround()) {
      movement = new Vec3(movement.x, 0.0, movement.z);
    }
    if (movement.lengthSqr() < 2.5E-4) {
      float walkSpeed = target.walkAnimation.speed(1.0F);
      if (walkSpeed < 0.02F) {
        return;
      }
      double yaw = Math.toRadians(target.yBodyRot);
      movement = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw)).scale(walkSpeed);
    }

    double trailingDistance = Math.clamp(target.getBbWidth() * 0.16, 0.14, 0.48);
    Vec3 fixedPosition = target.position().subtract(movement.normalize().scale(trailingDistance));
    EntropyLivingProjectionEntity projection =
        EIDEntities.ENTROPY_LIVING_PROJECTION.get().create(level);
    if (projection == null) {
      return;
    }
    float capturedYaw = target.yBodyRot;
    if (target instanceof Player player && DragonStateProvider.isDragon(player)) {
      capturedYaw = (float) MovementData.getData(player).bodyYaw;
    }
    projection.configureAcceleration(target, profile.band(), fixedPosition, capturedYaw);
    level.addFreshEntity(projection);
  }

  /** Applies the server-authoritative hit only after its diving projection has faded. */
  public static void completeReductionStrike(
      ServerPlayer caster, LivingEntity target, float damage, EntropyBand band) {
    if (target instanceof Player
        || !isValidCaster(caster)
        || target.level() != caster.level()
        || !target.isAlive()
        || target.isRemoved()
        || ExileService.isExiled(target)
        || !isTargetForMode(caster, target, Mode.REDUCTION)) {
      return;
    }
    if (target.hurt(areaDamage(caster), damage)) {
      Vec3 impactPosition =
          target.position().add(0.0, Math.max(0.35, target.getBbHeight() * 0.48), 0.0);
      EIDSoundscapes.playReductionStrikeImpact(caster.serverLevel(), impactPosition, band);
      spawnReductionStrikeImpactParticles(caster.serverLevel(), target, impactPosition, band);
    }
  }

  /** Frost and entropy contract into the struck target before a short crystalline rupture. */
  private static void spawnReductionStrikeImpactParticles(
      ServerLevel level, LivingEntity target, Vec3 center, EntropyBand band) {
    DustParticleOptions dust = new DustParticleOptions(band.particleColor, 0.82F);
    double ringRadius =
        Math.clamp(Math.max(target.getBbWidth() * 0.82, target.getBbHeight() * 0.28), 0.68, 1.8);
    double verticalRadius = Math.clamp(target.getBbHeight() * 0.34, 0.28, 1.2);
    double phase = level.random.nextDouble() * Math.PI * 2.0;
    for (int index = 0; index < 8; index++) {
      double angle = phase + index * Math.PI * 0.25;
      Vec3 particlePosition =
          center.add(
              Math.cos(angle) * ringRadius,
              Math.sin(angle * 2.0 + phase) * verticalRadius,
              Math.sin(angle) * ringRadius);
      Vec3 inward = center.subtract(particlePosition).normalize();
      level.sendParticles(
          dust,
          particlePosition.x,
          particlePosition.y,
          particlePosition.z,
          0,
          inward.x,
          inward.y,
          inward.z,
          0.16);
      ParticleOptions temporalFrost =
          index % 2 == 0 ? ParticleTypes.SNOWFLAKE : ParticleTypes.REVERSE_PORTAL;
      level.sendParticles(
          temporalFrost,
          particlePosition.x,
          particlePosition.y,
          particlePosition.z,
          0,
          inward.x,
          inward.y,
          inward.z,
          index % 2 == 0 ? 0.13 : 0.10);
    }
    level.sendParticles(
        ParticleTypes.SNOWFLAKE,
        center.x,
        center.y,
        center.z,
        10,
        ringRadius * 0.28,
        verticalRadius * 0.35,
        ringRadius * 0.28,
        0.055);
    level.sendParticles(
        ParticleTypes.CLOUD,
        center.x,
        center.y,
        center.z,
        5,
        ringRadius * 0.22,
        verticalRadius * 0.24,
        ringRadius * 0.22,
        0.035);
    level.sendParticles(
        ParticleTypes.ELECTRIC_SPARK,
        center.x,
        center.y,
        center.z,
        4,
        ringRadius * 0.18,
        verticalRadius * 0.20,
        ringRadius * 0.18,
        0.07);
  }

  private static boolean isSpatiallyValidTarget(
      ServerPlayer caster, LivingEntity target, Vec3 center, double radius) {
    return target.level() == caster.level()
        && target.isAlive()
        && !target.isRemoved()
        && !target.isSpectator()
        && !ExileService.isExiled(target)
        && center.distanceToSqr(target.position()) <= radius * radius;
  }

  private static boolean isTargetForMode(ServerPlayer caster, LivingEntity target, Mode mode) {
    boolean friendly = isFriendlyTarget(caster, target);
    if (mode == Mode.INCREASE) {
      return friendly;
    }
    if (friendly) {
      return false;
    }
    if (DragonSurvivalTargetingCompat.isEntityRelevant(
        TargetingMode.ENEMIES, caster, target, true)) {
      return true;
    }
    if (target instanceof Player otherPlayer) {
      return caster.canHarmPlayer(otherPlayer);
    }
    if (target instanceof TamableAnimal tamableAnimal
        && tamableAnimal.getOwner() instanceof Player ownerPlayer) {
      return caster.canHarmPlayer(ownerPlayer);
    }
    return false;
  }

  private static boolean isFriendlyTarget(ServerPlayer caster, LivingEntity target) {
    if (target == caster
        || DragonSurvivalTargetingCompat.isEntityRelevant(
            TargetingMode.ALLIES_AND_SELF, caster, target, false)
        || caster.isAlliedTo(target)
        || target.isAlliedTo(caster)) {
      return true;
    }
    if (target instanceof Player otherPlayer && !caster.canHarmPlayer(otherPlayer)) {
      return true;
    }
    if (!(target instanceof TamableAnimal tamableAnimal)) {
      return false;
    }

    LivingEntity owner = tamableAnimal.getOwner();
    if (owner == null) {
      return false;
    }
    if (owner == caster || caster.isAlliedTo(owner) || owner.isAlliedTo(caster)) {
      return true;
    }
    return owner instanceof Player ownerPlayer && !caster.canHarmPlayer(ownerPlayer);
  }

  private static void applyTargetEffect(LivingEntity target, Mode mode, AreaEffectProfile profile) {
    target.addEffect(
        new MobEffectInstance(
            targetEffect(mode),
            TARGET_EFFECT_DURATION_TICKS,
            targetAmplifier(mode, profile),
            false,
            false,
            true));
  }

  private static DamageSource areaDamage(ServerPlayer caster) {
    Holder<DamageType> damageType =
        caster
            .serverLevel()
            .registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE)
            .getHolderOrThrow(EIDDamageTypes.ENTROPY_ICE_AREA);
    return new DamageSource(damageType, caster, caster);
  }

  private static Holder<MobEffect> controlEffect(Mode mode) {
    return mode == Mode.REDUCTION
        ? EIDEffects.ENTROPY_REDUCTION_AREA_EFFECT
        : EIDEffects.ENTROPY_INCREASE_AREA_EFFECT;
  }

  private static Holder<MobEffect> targetEffect(Mode mode) {
    return mode == Mode.REDUCTION
        ? EIDEffects.TIME_SLOW_EFFECT
        : EIDEffects.TIME_ACCELERATION_EFFECT;
  }

  private static AreaEffectProfile targetProfile(Mode mode, int targetAmplifier) {
    List<AreaEffectProfile> profiles = targetProfiles(mode);
    return profiles.get(Math.clamp(targetAmplifier, 0, profiles.size() - 1));
  }

  private static List<AreaEffectProfile> targetProfiles(Mode mode) {
    return mode == Mode.REDUCTION ? REDUCTION_TARGET_PROFILES : INCREASE_TARGET_PROFILES;
  }

  private static List<AreaEffectProfile> buildTargetProfiles(Mode mode) {
    List<AreaEffectProfile> profiles = new ArrayList<>(LEVEL_COUNT * BAND_COUNT);
    for (EntropyBand band : EntropyBand.values()) {
      for (int skillIndex = 0; skillIndex < LEVEL_COUNT; skillIndex++) {
        profiles.add(profile(skillIndex, band));
      }
    }

    Comparator<AreaEffectProfile> comparator =
        Comparator.comparingDouble(
                (AreaEffectProfile profile) ->
                    mode == Mode.REDUCTION ? profile.reductionSpeed() : profile.increaseSpeed())
            .thenComparingDouble(
                profile ->
                    mode == Mode.REDUCTION ? profile.reductionArmor() : profile.increaseArmor())
            .thenComparingInt(EntropyIceAreaService::encodeControlAmplifier);
    profiles.sort(comparator);
    return List.copyOf(profiles);
  }

  private static void spawnClientParticles(
      Player caster, Mode mode, AreaEffectProfile profile, int elapsedTicks) {
    // Keep the shell on the gameplay radius; only its visual sampling density follows body size.
    Vec3 center = caster.position();
    DustParticleOptions dust =
        new DustParticleOptions(
            profile.band().particleColor, mode == Mode.REDUCTION ? 0.95F : 1.0F);
    ParticleOptions accent = accentParticle(profile.band());
    spawnBoundaryParticles(caster, center, profile.radius(), dust, mode, elapsedTicks);
    if (mode == Mode.REDUCTION) {
      spawnReductionParticles(caster, center, profile.radius(), dust, accent, elapsedTicks);
    } else {
      spawnIncreaseParticles(caster, center, profile.radius(), dust, accent, elapsedTicks);
    }
  }

  /** Three dotted great circles make the actual spherical gameplay boundary readable. */
  private static void spawnBoundaryParticles(
      Player caster,
      Vec3 center,
      double radius,
      DustParticleOptions dust,
      Mode mode,
      int elapsedTicks) {
    int points = Math.max(8, DragonVisualScale.particleCount(caster, BOUNDARY_PARTICLE_COUNT) / 3);
    double phase = elapsedTicks * (mode == Mode.REDUCTION ? -0.012 : 0.018);
    for (int ring = 0; ring < 3; ring++) {
      for (int index = 0; index < points; index++) {
        double angle = Math.PI * 2.0 * index / points + phase;
        double cosine = Math.cos(angle) * radius;
        double sine = Math.sin(angle) * radius;
        Vec3 offset =
            switch (ring) {
              case 0 -> new Vec3(cosine, 0.0, sine);
              case 1 -> new Vec3(cosine, sine, 0.0);
              default -> new Vec3(0.0, cosine, sine);
            };
        Vec3 position = center.add(offset);
        // Stationary motes describe the boundary; inner frost retains each mode's flow.
        caster.level().addParticle(dust, position.x, position.y, position.z, 0.0, 0.0, 0.0);
      }
    }
  }

  private static void spawnReductionParticles(
      Player caster,
      Vec3 center,
      double radius,
      DustParticleOptions dust,
      ParticleOptions accent,
      int elapsedTicks) {
    double phase = elapsedTicks * 0.035;
    int coloredParticleCount = DragonVisualScale.particleCount(caster, COLORED_PARTICLE_COUNT);
    int frostParticleStep =
        Math.max(
            1,
            coloredParticleCount / DragonVisualScale.particleCount(caster, FROST_PARTICLE_COUNT));
    int accentParticleStep =
        Math.max(
            1,
            coloredParticleCount / DragonVisualScale.particleCount(caster, ACCENT_PARTICLE_COUNT));
    for (int index = 0; index < coloredParticleCount; index++) {
      double y = 1.0 - 2.0 * (index + 0.5) / coloredParticleCount;
      double horizontal = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      double angle = index * GOLDEN_ANGLE + phase;
      Vec3 direction = new Vec3(Math.cos(angle) * horizontal, y, Math.sin(angle) * horizontal);
      double radiusFraction =
          0.28 + 0.72 * positiveFraction(index * 0.754877666 + elapsedTicks * 0.013);
      Vec3 position = center.add(direction.scale(radius * radiusFraction));
      Vec3 velocity = direction.scale(-0.045 * (0.65 + radiusFraction));
      caster
          .level()
          .addParticle(
              dust, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
      if (index % frostParticleStep == 0) {
        caster
            .level()
            .addParticle(
                ParticleTypes.SNOWFLAKE,
                position.x,
                position.y,
                position.z,
                velocity.x * 1.2,
                velocity.y * 1.2,
                velocity.z * 1.2);
      }
      if (index % accentParticleStep == 0) {
        caster
            .level()
            .addParticle(
                accent,
                position.x,
                position.y,
                position.z,
                velocity.x * 0.75,
                velocity.y * 0.75,
                velocity.z * 0.75);
      }
    }
  }

  private static void spawnIncreaseParticles(
      Player caster,
      Vec3 center,
      double radius,
      DustParticleOptions dust,
      ParticleOptions accent,
      int elapsedTicks) {
    double phase = elapsedTicks * 0.045;
    int coloredParticleCount = DragonVisualScale.particleCount(caster, COLORED_PARTICLE_COUNT);
    int frostParticleStep =
        Math.max(
            1,
            coloredParticleCount / DragonVisualScale.particleCount(caster, FROST_PARTICLE_COUNT));
    int accentParticleStep =
        Math.max(
            1,
            coloredParticleCount / DragonVisualScale.particleCount(caster, ACCENT_PARTICLE_COUNT));
    for (int index = 0; index < coloredParticleCount; index++) {
      double y = 1.0 - 2.0 * (index + 0.5) / coloredParticleCount;
      double horizontal = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      double angle = index * GOLDEN_ANGLE - phase;
      Vec3 direction = new Vec3(Math.cos(angle) * horizontal, y, Math.sin(angle) * horizontal);
      double radiusFraction =
          0.12 + 0.48 * positiveFraction(index * 0.618033989 + elapsedTicks * 0.017);
      Vec3 position = center.add(direction.scale(radius * radiusFraction));
      Vec3 velocity = direction.scale(0.055 * (0.8 + radiusFraction));
      caster
          .level()
          .addParticle(
              dust, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
      if (index % frostParticleStep == 0) {
        caster
            .level()
            .addParticle(
                ParticleTypes.SNOWFLAKE,
                position.x,
                position.y,
                position.z,
                velocity.x * 1.15,
                velocity.y * 1.15,
                velocity.z * 1.15);
      }
      if (index % accentParticleStep == 0) {
        caster
            .level()
            .addParticle(
                accent,
                position.x,
                position.y,
                position.z,
                velocity.x * 0.8,
                velocity.y * 0.8,
                velocity.z * 0.8);
      }
    }
  }

  private static ParticleOptions accentParticle(EntropyBand band) {
    return switch (band) {
      case LOW -> ParticleTypes.ELECTRIC_SPARK;
      case NORMAL -> ParticleTypes.SCULK_SOUL;
      case HIGH -> ParticleTypes.REVERSE_PORTAL;
    };
  }

  private static double positiveFraction(double value) {
    return value - Math.floor(value);
  }

  public enum Mode {
    REDUCTION,
    INCREASE
  }

  public enum EntropyBand {
    LOW(1.5, 2.0, 0.5, 0.5, new Vector3f(0.58F, 0.90F, 1.0F)),
    NORMAL(1.0, 1.0, 1.5, 1.0, new Vector3f(0.18F, 0.42F, 0.90F)),
    HIGH(0.5, 0.5, 2.0, 1.5, new Vector3f(0.42F, 0.08F, 0.62F));

    private final double reductionDamageMultiplier;
    private final double reductionArmorMultiplier;
    private final double increaseSpeedMultiplier;
    private final double increaseArmorMultiplier;
    private final Vector3f particleColor;

    EntropyBand(
        double reductionDamageMultiplier,
        double reductionArmorMultiplier,
        double increaseSpeedMultiplier,
        double increaseArmorMultiplier,
        Vector3f particleColor) {
      this.reductionDamageMultiplier = reductionDamageMultiplier;
      this.reductionArmorMultiplier = reductionArmorMultiplier;
      this.increaseSpeedMultiplier = increaseSpeedMultiplier;
      this.increaseArmorMultiplier = increaseArmorMultiplier;
      this.particleColor = particleColor;
    }
  }

  public record AreaEffectProfile(
      int skillIndex,
      EntropyBand band,
      double radius,
      int durationTicks,
      double reductionDamage,
      double reductionSpeed,
      double reductionArmor,
      double increaseSpeed,
      double increaseArmor) {}
}
