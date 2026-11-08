package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.network.EntropySkillVisualPayload;
import by.sapphirus.entropy_ice_dragon.network.EntropySkillVisualPayload.Kind;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Server-authoritative controller for the complete entropy chaos breath loop. */
public final class EntropyChaosBreathService {
  private static final int PULSE_INTERVAL_TICKS = 20;
  private static final int CONTROL_HEARTBEAT_GRACE_TICKS = 2;
  private static final double ENTROPY_COST_PER_PULSE = 0.3;
  private static final double PLAYER_DAMAGE_MULTIPLIER = 0.4;
  private static final double[] BASE_DAMAGE = {1.0, 2.0, 4.0, 8.0};
  private static final double[] BASE_RANGE = {6.0, 11.0, 17.0, 24.0};
  private static final double[] BASE_PROCESSING_ACCELERATION = {1.0, 2.0, 3.0, 4.0};
  private static final double[] BASE_CROP_ACCELERATION = {4.0, 8.0, 12.0, 16.0};
  private static final Map<UUID, BreathSession> SESSIONS = new HashMap<>();

  private EntropyChaosBreathService() {}

  public static void tick(ServerPlayer player, int amplifier) {
    if (!isValidCaster(player)) {
      stop(player.getUUID());
      return;
    }

    ServerLevel level = player.serverLevel();
    long gameTime = level.getGameTime();
    int skillIndex = Math.clamp(amplifier, 0, 3);
    BreathSession session = SESSIONS.get(player.getUUID());
    if (session == null || gameTime - session.lastControllerTick > CONTROL_HEARTBEAT_GRACE_TICKS) {
      EntropyTimeAccelerationService.stop(player.getUUID());
      session = new BreathSession(gameTime, gameTime + PULSE_INTERVAL_TICKS);
      SESSIONS.put(player.getUUID(), session);
      EIDSoundscapes.playChaosBreathStart(level, player.position());
    }
    session.lastControllerTick = gameTime;

    double entropy =
        EntropyFoodService.breathEntropy(player, EntropyAttachmentHandler.getEntropy(player));
    BreathParameters parameters = parameters(skillIndex, entropy);
    if (session.entropyBand != null && session.entropyBand != parameters.band()) {
      EIDSoundscapes.playEntropyStateShift(
          level, player.position(), parameters.band().ordinal() > session.entropyBand.ordinal());
    }
    session.entropyBand = parameters.band();
    EntropyBreathCone cone = EntropyBreathCone.fromPlayer(player, parameters.range());
    EntropyTimeAccelerationService.tick(
        player, cone, parameters.processingAcceleration(), parameters.cropAcceleration());

    if (gameTime >= session.nextPulseTick) {
      session.nextPulseTick = gameTime + PULSE_INTERVAL_TICKS;
      EIDSoundscapes.playChaosBreathAmbient(level, player.position());
      damageTargets(player, cone, parameters.damage());
      EntropyFoodProductionService.processPulse(player, cone, parameters.band());
      EntropyAttachmentHandler.subtractEntropy(player, ENTROPY_COST_PER_PULSE);
      EntropySkillVisualPayload.send(player, Kind.CHAOS_BREATH_PULSE, false, 0, Vec3.ZERO);
    }
  }

  public static BreathParameters parameters(int amplifier, double entropy) {
    int skillIndex = Math.clamp(amplifier, 0, 3);
    EntropyBand band = EntropyBand.fromEntropy(entropy);
    return new BreathParameters(
        BASE_DAMAGE[skillIndex] * band.damageMultiplier,
        BASE_RANGE[skillIndex] * band.rangeMultiplier,
        BASE_PROCESSING_ACCELERATION[skillIndex] * band.accelerationMultiplier,
        BASE_CROP_ACCELERATION[skillIndex] * band.accelerationMultiplier,
        band);
  }

  public static void stop(ServerPlayer player) {
    stop(player.getUUID());
  }

  public static void stop(UUID playerId) {
    SESSIONS.remove(playerId);
    EntropyTimeAccelerationService.stop(playerId);
  }

  private static boolean isValidCaster(ServerPlayer player) {
    return player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  private static void damageTargets(
      ServerPlayer player, EntropyBreathCone cone, double scaledDamage) {
    ServerLevel level = player.serverLevel();
    Holder<DamageType> damageType =
        level
            .registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE)
            .getHolderOrThrow(EIDDamageTypes.ENTROPY_CHAOS);
    DamageSource damageSource = new DamageSource(damageType, player, player);

    for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, cone.bounds())) {
      if (!isValidTarget(player, target)) {
        continue;
      }

      var hitPoint = cone.findHitPoint(target.getBoundingBox());
      if (hitPoint.isEmpty() || !hasLineOfSight(player, hitPoint.get())) {
        continue;
      }

      double damage =
          target.getMaxHealth() < 100.0F
              ? scaledDamage
              : target.getMaxHealth() * scaledDamage / 100.0;
      if (target instanceof Player) {
        damage *= PLAYER_DAMAGE_MULTIPLIER;
      }
      target.hurt(damageSource, (float) damage);
    }
  }

  private static boolean hasLineOfSight(ServerPlayer player, Vec3 targetPoint) {
    Vec3 origin = player.getEyePosition();
    return targetPoint.distanceToSqr(origin) <= 128.0 * 128.0
        && player
                .level()
                .clip(
                    new ClipContext(
                        origin,
                        targetPoint,
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        player))
                .getType()
            == HitResult.Type.MISS;
  }

  private static boolean isValidTarget(ServerPlayer player, LivingEntity target) {
    if (target == player
        || !target.isAlive()
        || target.isRemoved()
        || target.isSpectator()
        || player.isAlliedTo(target)
        || target.isAlliedTo(player)) {
      return false;
    }
    return !(target instanceof Player otherPlayer) || player.canHarmPlayer(otherPlayer);
  }

  public enum EntropyBand {
    LOW(1.0, 1.0, 1.0),
    MEDIUM(1.3, 1.1, 1.5),
    HIGH(1.6, 1.3, 2.0);

    private final double damageMultiplier;
    private final double rangeMultiplier;
    private final double accelerationMultiplier;

    EntropyBand(double damageMultiplier, double rangeMultiplier, double accelerationMultiplier) {
      this.damageMultiplier = damageMultiplier;
      this.rangeMultiplier = rangeMultiplier;
      this.accelerationMultiplier = accelerationMultiplier;
    }

    public static EntropyBand fromEntropy(double entropy) {
      double clampedEntropy = EntropyAttachmentHandler.clamp(entropy);
      if (clampedEntropy < 8.0) {
        return LOW;
      }
      if (clampedEntropy < 14.0) {
        return MEDIUM;
      }
      return HIGH;
    }
  }

  public record BreathParameters(
      double damage,
      double range,
      double processingAcceleration,
      double cropAcceleration,
      EntropyBand band) {}

  private static final class BreathSession {
    private long lastControllerTick;
    private long nextPulseTick;
    private EntropyBand entropyBand;

    private BreathSession(long lastControllerTick, long nextPulseTick) {
      this.lastControllerTick = lastControllerTick;
      this.nextPulseTick = nextPulseTick;
    }
  }
}
