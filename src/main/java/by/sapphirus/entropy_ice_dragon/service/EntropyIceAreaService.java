package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.targeting.TargetingMode;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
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
  private static final int SCAN_INTERVAL_TICKS = 5;
  private static final int TARGET_EFFECT_DURATION_TICKS = 15;
  private static final int DAMAGE_INTERVAL_TICKS = 20;
  private static final int STACK_INTERVAL_TICKS = 100;
  private static final int PARTICLE_INTERVAL_TICKS = 10;
  private static final int SHELL_PARTICLE_COUNT = 30;
  private static final int FLOW_PARTICLE_COUNT = 6;
  private static final double ENTROPY_GAIN = 5.0;
  private static final double[] BASE_RADIUS = {8.0, 12.0, 16.0, 20.0};
  private static final int[] DURATION_TICKS = {200, 400, 600, 800};
  private static final double[] BASE_DAMAGE = {5.0, 10.0, 20.0, 40.0};
  private static final double[] BASE_SPEED = {0.15, 0.30, 0.45, 0.60};
  private static final double[] BASE_ARMOR = {2.0, 4.0, 6.0, 8.0};
  private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));
  private static final Vec3[] ICOSAHEDRON_VERTICES = createIcosahedronVertices();
  private static final List<int[]> ICOSAHEDRON_EDGES = createIcosahedronEdges();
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
      if (elapsedTicks % PARTICLE_INTERVAL_TICKS == 0) {
        spawnClientParticles(caster, mode, profile, elapsedTicks);
      }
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
    if (elapsedTicks % SCAN_INTERVAL_TICKS == 0) {
      scan(serverPlayer, mode, profile, elapsedTicks % DAMAGE_INTERVAL_TICKS == 0);
    }
    return true;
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

  public static int particlesPerEmission() {
    return SHELL_PARTICLE_COUNT + FLOW_PARTICLE_COUNT;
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
        BASE_ARMOR[skillIndex] * band.increaseArmorMultiplier);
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
      ServerPlayer caster, Mode mode, AreaEffectProfile profile, boolean damagePulse) {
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
    DamageSource damageSource = damagePulse && mode == Mode.REDUCTION ? areaDamage(caster) : null;

    if (mode == Mode.INCREASE) {
      applyTargetEffect(caster, mode, profile);
    }

    for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, bounds)) {
      if (target == caster
          || !isSpatiallyValidTarget(caster, target, center, radius)
          || !isTargetForMode(caster, target, mode)) {
        continue;
      }

      applyTargetEffect(target, mode, profile);
      if (damageSource != null) {
        target.hurt(damageSource, (float) profile.reductionDamage());
      }
    }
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
    if (TargetingMode.ENEMIES.isEntityRelevant(caster, target)) {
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
        || TargetingMode.ALLIES_AND_SELF.isEntityRelevant(caster, target)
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
    Vec3 center =
        new Vec3(caster.getX(), caster.getY() + caster.getBbHeight() * 0.5, caster.getZ());
    DustParticleOptions dust =
        new DustParticleOptions(profile.band().particleColor, mode == Mode.REDUCTION ? 0.8F : 0.9F);
    if (mode == Mode.REDUCTION) {
      spawnReductionParticles(caster, center, profile.radius(), dust, elapsedTicks);
    } else {
      spawnIncreaseParticles(caster, center, profile.radius(), dust, elapsedTicks);
    }
  }

  private static void spawnReductionParticles(
      Player caster, Vec3 center, double radius, DustParticleOptions dust, int elapsedTicks) {
    double phase = elapsedTicks * 0.035;
    for (int index = 0; index < SHELL_PARTICLE_COUNT; index++) {
      double y = 1.0 - 2.0 * (index + 0.5) / SHELL_PARTICLE_COUNT;
      double horizontal = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      double angle = index * GOLDEN_ANGLE + phase;
      Vec3 direction = new Vec3(Math.cos(angle) * horizontal, y, Math.sin(angle) * horizontal);
      Vec3 position = center.add(direction.scale(radius));
      Vec3 velocity = direction.scale(-0.055);
      caster
          .level()
          .addParticle(
              dust, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
    }

    for (int index = 0; index < FLOW_PARTICLE_COUNT; index++) {
      double angle = phase + index * (Math.PI * 2.0) / FLOW_PARTICLE_COUNT;
      Vec3 direction =
          new Vec3(Math.cos(angle), (index % 3 - 1) * 0.35, Math.sin(angle)).normalize();
      Vec3 position = center.add(direction.scale(radius * 0.75));
      Vec3 velocity = direction.scale(-0.09);
      caster
          .level()
          .addParticle(
              ParticleTypes.SNOWFLAKE,
              position.x,
              position.y,
              position.z,
              velocity.x,
              velocity.y,
              velocity.z);
    }
  }

  private static void spawnIncreaseParticles(
      Player caster, Vec3 center, double radius, DustParticleOptions dust, int elapsedTicks) {
    double phase = elapsedTicks / (double) PARTICLE_INTERVAL_TICKS * 0.173;
    for (int index = 0; index < ICOSAHEDRON_EDGES.size(); index++) {
      int[] edge = ICOSAHEDRON_EDGES.get(index);
      Vec3 start = ICOSAHEDRON_VERTICES[edge[0]];
      Vec3 end = ICOSAHEDRON_VERTICES[edge[1]];
      double interpolation = positiveFraction(phase + index * 0.6180339887498948);
      Vec3 position =
          center.add(start.scale(1.0 - interpolation).add(end.scale(interpolation)).scale(radius));
      caster.level().addParticle(dust, position.x, position.y, position.z, 0.0, 0.0, 0.0);
    }

    for (int index = 0; index < FLOW_PARTICLE_COUNT; index++) {
      Vec3 direction = ICOSAHEDRON_VERTICES[(index * 2 + elapsedTicks / 10) % 12];
      Vec3 position = center.add(direction.scale(radius * 0.15));
      Vec3 velocity = direction.scale(0.10);
      caster
          .level()
          .addParticle(
              ParticleTypes.SNOWFLAKE,
              position.x,
              position.y,
              position.z,
              velocity.x,
              velocity.y,
              velocity.z);
    }
  }

  private static double positiveFraction(double value) {
    return value - Math.floor(value);
  }

  private static Vec3[] createIcosahedronVertices() {
    double phi = (1.0 + Math.sqrt(5.0)) / 2.0;
    return new Vec3[] {
      new Vec3(0.0, -1.0, -phi).normalize(),
      new Vec3(0.0, -1.0, phi).normalize(),
      new Vec3(0.0, 1.0, -phi).normalize(),
      new Vec3(0.0, 1.0, phi).normalize(),
      new Vec3(-1.0, -phi, 0.0).normalize(),
      new Vec3(-1.0, phi, 0.0).normalize(),
      new Vec3(1.0, -phi, 0.0).normalize(),
      new Vec3(1.0, phi, 0.0).normalize(),
      new Vec3(-phi, 0.0, -1.0).normalize(),
      new Vec3(phi, 0.0, -1.0).normalize(),
      new Vec3(-phi, 0.0, 1.0).normalize(),
      new Vec3(phi, 0.0, 1.0).normalize()
    };
  }

  private static List<int[]> createIcosahedronEdges() {
    double shortestDistance = Double.POSITIVE_INFINITY;
    for (int first = 0; first < ICOSAHEDRON_VERTICES.length; first++) {
      for (int second = first + 1; second < ICOSAHEDRON_VERTICES.length; second++) {
        shortestDistance =
            Math.min(
                shortestDistance,
                ICOSAHEDRON_VERTICES[first].distanceToSqr(ICOSAHEDRON_VERTICES[second]));
      }
    }

    List<int[]> edges = new ArrayList<>(SHELL_PARTICLE_COUNT);
    for (int first = 0; first < ICOSAHEDRON_VERTICES.length; first++) {
      for (int second = first + 1; second < ICOSAHEDRON_VERTICES.length; second++) {
        double distance = ICOSAHEDRON_VERTICES[first].distanceToSqr(ICOSAHEDRON_VERTICES[second]);
        if (Math.abs(distance - shortestDistance) < 1.0E-6) {
          edges.add(new int[] {first, second});
        }
      }
    }
    return List.copyOf(edges);
  }

  public enum Mode {
    REDUCTION,
    INCREASE
  }

  public enum EntropyBand {
    LOW(1.5, 2.0, 0.5, 0.5, new Vector3f(0.25F, 0.85F, 1.0F)),
    NORMAL(1.0, 1.0, 1.5, 1.0, new Vector3f(0.45F, 0.35F, 1.0F)),
    HIGH(0.5, 0.5, 2.0, 1.5, new Vector3f(1.0F, 0.2F, 0.55F));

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
