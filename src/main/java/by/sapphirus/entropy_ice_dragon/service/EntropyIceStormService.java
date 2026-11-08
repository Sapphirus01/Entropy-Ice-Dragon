package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.targeting.TargetingMode;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.compat.DragonSurvivalTargetingCompat;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity.GameplaySource;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIcicleItemDisplayEntity;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIcicleItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Server-authoritative state and gameplay for one entropy ice storm effect. */
public final class EntropyIceStormService {
  public static final double CHAOS_ENTROPY_THRESHOLD = 10.0;
  public static final double DAMAGE_MULTIPLIER = 1.25;

  private static final double ADULT_GROWTH = 40.0;
  private static final double ENTROPY_GAIN = 10.0;
  private static final int ATTACK_INTERVAL_TICKS = 20;
  private static final int DISPLAY_COUNT = 13;
  private static final double DISPLAY_ORBIT_SPEED = 0.315;
  private static final double DISPLAY_RADIUS_AT_GROWTH_70 =
      Math.sqrt(DragonVisualScale.SCALE_AT_GROWTH_70);
  private static final double INNER_RADIUS_MULTIPLIER = 4.0;
  private static final double OUTER_RADIUS_MULTIPLIER = 7.0;
  private static final float OUTER_NORMAL_DAMAGE = 10.0F;
  private static final double INNER_CHAOS_BASE_PERCENT = 5.0;
  private static final double OUTER_CHAOS_PERCENT = 5.0;
  private static final float INNER_CHAOS_MINIMUM_DAMAGE = 10.0F;
  private static final float OUTER_CHAOS_MINIMUM_DAMAGE = 7.0F;
  private static final float CHAOS_AREA_CHANCE = 0.30F;
  private static final float CHAOS_PROJECTILE_CHANCE = 0.20F;
  private static final double KNOCKBACK_STRENGTH = 0.5;
  private static final double MIN_DIRECTION_LENGTH_SQR = 1.0E-12;

  private EntropyIceStormService() {}

  public static boolean isChaosEntropy(double entropy) {
    return EntropyAttachmentHandler.clamp(entropy) >= CHAOS_ENTROPY_THRESHOLD;
  }

  public static void onEffectStarted(ServerPlayer player, int amplifier) {
    if (EntropyReverseScaleService.isRestoring(player)) {
      return;
    }

    // Loading, changing dimension, rebuilding displays and refreshing the same effect must not
    // repeat the cast transaction.
    if (player.hasData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT)) {
      if (!ensurePersistentState(player)) {
        rejectInvalidEffect(player);
      }
      return;
    }

    if (!isValidCaster(player)) {
      rejectInvalidEffect(player);
      return;
    }

    double entropyBeforeCast = EntropyAttachmentHandler.getEntropy(player);
    int storedStacks = EntropyIceStackService.getStacks(player);
    boolean chaosEnabled = isChaosEntropy(entropyBeforeCast);

    player.setData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT, storedStacks);
    player.setData(EIDAttachments.ENTROPY_ICE_STORM_CHAOS_ENABLED, chaosEnabled);
    EntropyIceStackService.clearStacks(player);
    EntropyAttachmentHandler.addEntropy(player, ENTROPY_GAIN);
    player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK);
    player.setData(
        EIDAttachments.ENTROPY_ICE_STORM_NEXT_ATTACK_GAME_TIME, player.serverLevel().getGameTime());
    rebuildDisplays(player);
    EIDSoundscapes.playStormStart(player.serverLevel(), player.position(), chaosEnabled);
  }

  public static void applyDamagePulse(ServerPlayer player, int amplifier) {
    MobEffectInstance stormEffect = player.getEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT);
    if (!isUsablePlayer(player) || stormEffect == null || !ensurePersistentState(player)) {
      return;
    }

    if (Math.floorMod(stormEffect.getDuration(), 60) == 0) {
      EIDSoundscapes.playStormAmbient(
          player.serverLevel(), player.position(), chaosEnabled(player));
    }

    double scaleRoot = Math.sqrt(Math.max(0.0, player.getScale()));
    if (!Double.isFinite(scaleRoot) || scaleRoot <= 0.0) {
      return;
    }

    double innerRadius = INNER_RADIUS_MULTIPLIER * scaleRoot;
    double outerRadius = OUTER_RADIUS_MULTIPLIER * scaleRoot;
    Vec3 center = player.position();
    AABB candidates =
        new AABB(
            center.x - outerRadius,
            center.y - outerRadius,
            center.z - outerRadius,
            center.x + outerRadius,
            center.y + outerRadius,
            center.z + outerRadius);
    ServerLevel level = player.serverLevel();
    DamageSource normalDamage = damageSource(player, EIDDamageTypes.ENTROPY_ICE_STORM);
    boolean chaosEnabled = player.getData(EIDAttachments.ENTROPY_ICE_STORM_CHAOS_ENABLED);
    DamageSource chaosDamage =
        chaosEnabled ? damageSource(player, EIDDamageTypes.ENTROPY_ICE_STORM_CHAOS) : null;
    int skillLevel = (int) Math.clamp((long) amplifier + 1L, 1L, (long) Integer.MAX_VALUE);
    double innerRadiusSqr = innerRadius * innerRadius;
    double outerRadiusSqr = outerRadius * outerRadius;
    RandomSource random = level.getRandom();

    for (Entity target :
        level.getEntities(player, candidates, entity -> isValidOrbitTarget(player, entity))) {
      double distanceSqr = center.distanceToSqr(target.position());
      if (!Double.isFinite(distanceSqr) || distanceSqr > outerRadiusSqr) {
        continue;
      }

      boolean innerLayer = distanceSqr <= innerRadiusSqr;
      boolean useChaos = chaosEnabled && random.nextFloat() < CHAOS_AREA_CHANCE;
      float damage =
          useChaos
              ? chaosAreaDamage(target, innerLayer, skillLevel)
              : normalAreaDamage(innerLayer, skillLevel);
      damage = (float) Math.min(damage * DAMAGE_MULTIPLIER, (double) Float.MAX_VALUE);
      if (target.hurt(useChaos ? chaosDamage : normalDamage, damage)) {
        applyKnockback(player, target);
      }
    }
  }

  public static boolean tryAttack(ServerPlayer player) {
    if (!isUsablePlayer(player)
        || !player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)
        || !ensurePersistentState(player)) {
      return false;
    }

    ServerLevel level = player.serverLevel();
    long currentGameTime = level.getGameTime();
    long nextAttackGameTime =
        player.getData(EIDAttachments.ENTROPY_ICE_STORM_NEXT_ATTACK_GAME_TIME);
    if (currentGameTime < nextAttackGameTime) {
      return false;
    }

    int storedStacks = player.getData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT);
    int upperBound = 2 + Math.floorDiv(storedStacks, 3);
    int count = level.getRandom().nextInt(upperBound) + 3;
    int spawned = spawnVolley(level, player, count);
    if (spawned <= 0) {
      return false;
    }

    player.setData(
        EIDAttachments.ENTROPY_ICE_STORM_NEXT_ATTACK_GAME_TIME,
        saturatingAdd(currentGameTime, ATTACK_INTERVAL_TICKS));
    return true;
  }

  public static void reconcileAvailablePlayer(ServerPlayer player) {
    if (!player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)) {
      clearState(player);
      return;
    }
    if (!ensurePersistentState(player)) {
      rejectInvalidEffect(player);
    }
  }

  public static void reconcileDisplays(ServerPlayer player) {
    OrbitingEntropyIcicleItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    if (player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT) && ensurePersistentState(player)) {
      rebuildDisplays(player);
    }
  }

  public static void restoreFromSnapshot(
      ServerPlayer player,
      int storedStacks,
      boolean legacyStormOnAttack,
      boolean chaosEnabled,
      int attackCooldownTicks) {
    player.setData(
        EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT,
        EntropyIceStackService.clampStacks(storedStacks));
    player.setData(EIDAttachments.ENTROPY_ICE_STORM_CHAOS_ENABLED, chaosEnabled);
    player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK);
    int remainingTicks =
        attackCooldownTicks >= 0
            ? Math.clamp(attackCooldownTicks, 0, ATTACK_INTERVAL_TICKS)
            : (legacyStormOnAttack ? 0 : ATTACK_INTERVAL_TICKS);
    player.setData(
        EIDAttachments.ENTROPY_ICE_STORM_NEXT_ATTACK_GAME_TIME,
        saturatingAdd(player.serverLevel().getGameTime(), remainingTicks));
    rebuildDisplays(player);
  }

  public static boolean chaosEnabled(ServerPlayer player) {
    Boolean value = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_STORM_CHAOS_ENABLED);
    return Boolean.TRUE.equals(value);
  }

  public static int remainingAttackCooldownTicks(ServerPlayer player) {
    Long nextAttack =
        player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_STORM_NEXT_ATTACK_GAME_TIME);
    if (nextAttack == null) {
      Boolean legacy = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK);
      return Boolean.TRUE.equals(legacy) ? 0 : ATTACK_INTERVAL_TICKS;
    }
    long remaining = nextAttack - player.serverLevel().getGameTime();
    return (int) Math.clamp(remaining, 0L, (long) ATTACK_INTERVAL_TICKS);
  }

  public static void clearState(Player player) {
    OrbitingEntropyIcicleItemDisplayManager.getInstance().destroyAllForPlayer(player.getUUID());
    player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK);
    player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT);
    player.removeData(EIDAttachments.ENTROPY_ICE_STORM_CHAOS_ENABLED);
    player.removeData(EIDAttachments.ENTROPY_ICE_STORM_NEXT_ATTACK_GAME_TIME);
  }

  /** Updates presentation only; the established twenty-tick damage pulse is unchanged. */
  public static void tickFinale(ServerPlayer player) {
    MobEffectInstance effect = player.getEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT);
    if (effect != null
        && effect.getDuration() > 20
        && OrbitingEntropyIcicleItemDisplayManager.getInstance()
            .getDisplaysForPlayer(player.getUUID())
            .stream()
            .anyMatch(OrbitingEntropyIcicleItemDisplayEntity::isFinale)) {
      // A duration refresh may move an already-preparing storm away from its expiry window.
      rebuildDisplays(player);
    }
    if (effect != null
        && effect.getDuration() > 0
        && effect.getDuration() <= 20
        && isValidCaster(player)
        && ensurePersistentState(player)
        && !EntropyReverseScaleService.isRestoring(player)) {
      prepareFinale(player, effect.getDuration());
    }
  }

  private static List<OrbitingEntropyIcicleItemDisplayEntity> prepareFinale(
      ServerPlayer player, int remainingTicks) {
    int count =
        15
            + EntropyIceStackService.clampStacks(
                player.getData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT));
    OrbitingEntropyIcicleItemDisplayManager manager =
        OrbitingEntropyIcicleItemDisplayManager.getInstance();
    List<OrbitingEntropyIcicleItemDisplayEntity> displays =
        new ArrayList<>(manager.getDisplaysForPlayer(player.getUUID()));
    displays.removeIf(display -> display.isRemoved() || display.level() != player.serverLevel());
    List<OrbitingEntropyIcicleItemDisplayEntity> slots =
        new ArrayList<>(java.util.Collections.nCopies(count, null));
    for (OrbitingEntropyIcicleItemDisplayEntity display : displays) {
      int slot = display.finaleIndex();
      if (slot >= 0 && slot < count && slots.get(slot) == null) {
        slots.set(slot, display);
      }
    }
    // Preserve assigned phases when one missing entity is recreated; never renumber the survivors.
    for (OrbitingEntropyIcicleItemDisplayEntity display : displays) {
      if (display.isFinale()) {
        continue;
      }
      int slot = slots.indexOf(null);
      if (slot >= 0) {
        slots.set(slot, display);
      }
    }
    long endTick = player.serverLevel().getGameTime() + Math.max(0, remainingTicks);
    for (int index = 0; index < count; index++) {
      boolean added = slots.get(index) == null;
      OrbitingEntropyIcicleItemDisplayEntity display = slots.get(index);
      if (added) {
        boolean chaos = chaosEnabled(player) && index % 5 == 0;
        display =
            manager.createRandomOrbitingItem(
                player,
                player.serverLevel(),
                (chaos ? EIDItems.ENTROPY_CHAOS_ICICLE : EIDItems.ENTROPY_ICICLE)
                    .get()
                    .getDefaultInstance(),
                7 * DISPLAY_RADIUS_AT_GROWTH_70,
                DISPLAY_ORBIT_SPEED);
        slots.set(index, display);
      }
      display.beginFinale(index, count, endTick, added);
      if (remainingTicks <= 0 && display.refillScale(0) <= 0.001F) {
        display.completeFinaleGrowth();
      }
    }
    return slots;
  }

  /** Only natural expiry releases the remaining crystals; other cleanup remains harmless. */
  public static void onEffectExpired(ServerPlayer player) {
    if (!isValidCaster(player)
        || EntropyReverseScaleService.isRestoring(player)
        || !ensurePersistentState(player)) {
      clearState(player);
      return;
    }
    // Read the consumed stack snapshot before removing the marker. Refill/left-click shots do not
    // change this budget; a cancelled/removed effect never enters this natural-expiry path.
    List<OrbitingEntropyIcicleItemDisplayEntity> displays = prepareFinale(player, 0);
    // Consume the cast marker before spawning: repeated/reentrant expiry cannot release twice.
    player.removeData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT);
    int released = 0;
    boolean chaos = chaosEnabled(player);
    try {
      for (OrbitingEntropyIcicleItemDisplayEntity display : displays) {
        if (display.isRemoved() || display.level() != player.serverLevel()) {
          continue;
        }
        if (EntropyIcicleEntity.releaseFromStormOrbit(player.serverLevel(), player, display)) {
          released++;
        }
      }
    } finally {
      clearState(player);
    }
    if (released > 0) {
      // One ensemble cue for the entire 15..35 projectile salvo.
      EIDSoundscapes.playIcicleShoot(player.serverLevel(), player.position(), chaos, 0.92F);
    }
  }

  public static void clearDeathClone(ServerPlayer original, ServerPlayer clone) {
    clearState(original);
    clearState(clone);
  }

  private static boolean ensurePersistentState(ServerPlayer player) {
    Integer storedStacks =
        player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT);
    if (storedStacks == null || storedStacks < 0) {
      return false;
    }
    int normalizedStacks = EntropyIceStackService.clampStacks(storedStacks);
    if (normalizedStacks != storedStacks) {
      player.setData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT, normalizedStacks);
    }

    if (!player.hasData(EIDAttachments.ENTROPY_ICE_STORM_CHAOS_ENABLED)) {
      // Saves from before the mixed storm mode safely remain normal storms.
      player.setData(EIDAttachments.ENTROPY_ICE_STORM_CHAOS_ENABLED, false);
    }

    Long nextAttack =
        player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_STORM_NEXT_ATTACK_GAME_TIME);
    if (nextAttack == null) {
      Boolean legacy = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK);
      long migratedTime =
          Boolean.TRUE.equals(legacy)
              ? player.serverLevel().getGameTime()
              : saturatingAdd(player.serverLevel().getGameTime(), ATTACK_INTERVAL_TICKS);
      player.setData(EIDAttachments.ENTROPY_ICE_STORM_NEXT_ATTACK_GAME_TIME, migratedTime);
    } else if (nextAttack < 0L) {
      player.setData(
          EIDAttachments.ENTROPY_ICE_STORM_NEXT_ATTACK_GAME_TIME,
          player.serverLevel().getGameTime());
    }
    return true;
  }

  private static void rejectInvalidEffect(ServerPlayer player) {
    clearState(player);
    if (player.getServer() != null) {
      player
          .getServer()
          .execute(
              () -> {
                if (player.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)
                    && !player.hasData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT)) {
                  player.removeEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT);
                }
              });
    }
  }

  private static boolean isValidCaster(ServerPlayer player) {
    return isUsablePlayer(player)
        && PlayerUtil.playerIsEntropyIceDragon(player)
        && DragonStateProvider.getData(player).getGrowth() >= ADULT_GROWTH;
  }

  private static boolean isUsablePlayer(ServerPlayer player) {
    return player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && !ExileService.isExiled(player);
  }

  private static boolean isValidOrbitTarget(ServerPlayer caster, Entity target) {
    if (target == caster
        || target.level() != caster.level()
        || !target.isAlive()
        || target.isRemoved()
        || target.isSpectator()
        || target instanceof Display
        || (target instanceof Projectile projectile && projectile.getOwner() == caster)
        || (target instanceof LivingEntity living && ExileService.isExiled(living))) {
      return false;
    }
    // The orbit cuts through neutral creatures, pets and damageable non-living entities too.
    // Let each entity's hurt implementation enforce damage immunity and server PvP rules.
    return !(target instanceof Player otherPlayer) || caster.canHarmPlayer(otherPlayer);
  }

  /** Released projectiles retain their existing enemy-only targeting. */
  public static boolean isValidEnemyTarget(ServerPlayer caster, LivingEntity target) {
    if (target == caster
        || target.level() != caster.level()
        || !target.isAlive()
        || target.isRemoved()
        || target.isSpectator()
        || ExileService.isExiled(target)
        || isFriendlyTarget(caster, target)) {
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
    if (DragonSurvivalTargetingCompat.isEntityRelevant(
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

  private static float normalAreaDamage(boolean innerLayer, int skillLevel) {
    if (!innerLayer) {
      return OUTER_NORMAL_DAMAGE;
    }
    double damage = 10.0 + (double) skillLevel * 2.0;
    return finiteDamage(damage, OUTER_NORMAL_DAMAGE);
  }

  private static float chaosAreaDamage(Entity target, boolean innerLayer, int skillLevel) {
    float maxHealth = target instanceof LivingEntity living ? living.getMaxHealth() : 0.0F;
    double percent = innerLayer ? INNER_CHAOS_BASE_PERCENT + skillLevel : OUTER_CHAOS_PERCENT;
    double scaledDamage = (double) maxHealth * percent / 100.0;
    float minimum = innerLayer ? INNER_CHAOS_MINIMUM_DAMAGE : OUTER_CHAOS_MINIMUM_DAMAGE;
    return finiteDamage(Math.max(minimum, scaledDamage), minimum);
  }

  private static float finiteDamage(double damage, float fallback) {
    if (!Double.isFinite(damage) || damage <= 0.0) {
      return fallback;
    }
    return (float) Math.min(damage, (double) Float.MAX_VALUE);
  }

  private static DamageSource damageSource(
      ServerPlayer player, net.minecraft.resources.ResourceKey<DamageType> key) {
    Holder<DamageType> damageType =
        player
            .serverLevel()
            .registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE)
            .getHolderOrThrow(key);
    return new DamageSource(damageType, player, player);
  }

  private static void applyKnockback(ServerPlayer caster, Entity target) {
    Vec3 direction = target.position().subtract(caster.position());
    double horizontalLengthSqr = direction.x * direction.x + direction.z * direction.z;
    if (!Double.isFinite(horizontalLengthSqr) || horizontalLengthSqr <= MIN_DIRECTION_LENGTH_SQR) {
      return;
    }
    double inverseLength = 1.0 / Math.sqrt(horizontalLengthSqr);
    double x = direction.x * inverseLength * KNOCKBACK_STRENGTH;
    double z = direction.z * inverseLength * KNOCKBACK_STRENGTH;
    if (Double.isFinite(x) && Double.isFinite(z)) {
      target.push(x, 0.0, z);
    }
  }

  private static int spawnVolley(ServerLevel level, ServerPlayer player, int count) {
    tickFinale(player);
    RandomSource random = level.getRandom();
    boolean chaosEnabled = player.getData(EIDAttachments.ENTROPY_ICE_STORM_CHAOS_ENABLED);
    OrbitingEntropyIcicleItemDisplayManager manager =
        OrbitingEntropyIcicleItemDisplayManager.getInstance();
    List<OrbitingEntropyIcicleItemDisplayEntity> displays =
        new ArrayList<>(manager.getDisplaysForPlayer(player.getUUID()));
    displays.removeIf(display -> display.isRemoved() || display.level() != level);
    if (displays.size() < count) {
      rebuildDisplays(player);
      displays = new ArrayList<>(manager.getDisplaysForPlayer(player.getUUID()));
    }
    // Prefer the forward-facing orbit slots, using the same clock and trajectory as clients.
    Vec3 look = player.getLookAngle();
    displays.sort(
        Comparator.comparingDouble(
                (OrbitingEntropyIcicleItemDisplayEntity display) ->
                    display
                        .orbitPosition(player, 0.0F)
                        .subtract(player.getEyePosition())
                        .normalize()
                        .dot(look))
            .reversed());
    int spawned = 0;

    for (int index = 0; index < count && !displays.isEmpty(); index++) {
      boolean chaos = chaosEnabled && random.nextFloat() < CHAOS_PROJECTILE_CHANCE;
      int selected = 0;
      for (int candidate = 0; candidate < displays.size(); candidate++) {
        boolean chaosDisplay =
            displays.get(candidate).getDisplayItem().is(EIDItems.ENTROPY_CHAOS_ICICLE.get());
        if (chaosDisplay == chaos) {
          selected = candidate;
          break;
        }
      }
      OrbitingEntropyIcicleItemDisplayEntity display = displays.remove(selected);
      GameplaySource source = chaos ? GameplaySource.STORM_CHAOS : GameplaySource.STORM;
      if (EntropyIcicleEntity.spawnFromOrbit(level, player, display, source)) {
        spawned++;
      }
    }
    return spawned;
  }

  private static void rebuildDisplays(ServerPlayer player) {
    OrbitingEntropyIcicleItemDisplayManager manager =
        OrbitingEntropyIcicleItemDisplayManager.getInstance();
    manager.destroyAllForPlayer(player.getUUID());
    boolean chaosEnabled = chaosEnabled(player);
    RandomSource random = player.getRandom();

    for (int index = 0; index < DISPLAY_COUNT; index++) {
      boolean chaosDisplay = chaosEnabled && index % 5 == 0;
      int radiusOffset = random.nextInt(6) - 3;
      manager.createRandomOrbitingItem(
          player,
          player.serverLevel(),
          (chaosDisplay ? EIDItems.ENTROPY_CHAOS_ICICLE : EIDItems.ENTROPY_ICICLE)
              .get()
              .getDefaultInstance(),
          (7 + radiusOffset) * DISPLAY_RADIUS_AT_GROWTH_70,
          DISPLAY_ORBIT_SPEED);
    }
  }

  private static long saturatingAdd(long value, int increment) {
    return value > Long.MAX_VALUE - increment ? Long.MAX_VALUE : value + increment;
  }
}
