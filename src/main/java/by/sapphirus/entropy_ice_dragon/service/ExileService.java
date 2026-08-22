package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.server.containers.DragonContainer;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyLivingProjectionEntity;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Server-authoritative lifecycle and isolation state for the exile effect. */
public final class ExileService {
  private static final int PARTICLE_INTERVAL_TICKS = 4;
  private static final int AGGRO_RECONCILE_INTERVAL_TICKS = 20;
  private static final int PROJECTION_RECONCILE_INTERVAL_TICKS = 10;
  private static final double AGGRO_CLEAR_RADIUS = 64.0;
  private static final DustParticleOptions EXILE_FROST_DUST =
      new DustParticleOptions(new Vector3f(0.42F, 0.76F, 1.0F), 0.6F);

  private ExileService() {}

  public static boolean isExiled(LivingEntity entity) {
    return entity.hasEffect(EIDEffects.EXILE_EFFECT);
  }

  public static void onEffectStarted(LivingEntity target) {
    reconcileDimensions(target);
    if (target.level().isClientSide) {
      return;
    }

    if (acquireControl(target, false)) {
      onControlAcquired(target);
    }
    stopWorldInteraction(target);
    ensureExileProjections(target);
    syncEffectToTracking(target);
  }

  /** Called every effect tick and by local lifecycle reconciliation. */
  public static void ensureManaged(LivingEntity target) {
    reconcileDimensions(target);
    if (target.level().isClientSide || !isExiled(target)) {
      return;
    }

    if (!EntityControlStateService.hasController(
        target, EntityControlStateService.Controller.EXILE)) {
      if (acquireControl(target, true)) {
        onControlAcquired(target);
      }
    }
    EntityControlStateService.maintain(target);
    stopWorldInteraction(target);
    if (target.tickCount % PROJECTION_RECONCILE_INTERVAL_TICKS == 0) {
      ensureExileProjections(target);
    }
    if (target instanceof ServerPlayer player
        && target.tickCount % AGGRO_RECONCILE_INTERVAL_TICKS == 0) {
      clearNearbyAggro(player);
    }
    spawnPositionParticles(target);
  }

  /**
   * Remove/Expired events fire before the effect leaves the active map. Queueing reconciliation
   * avoids releasing a lease for a removal that is later cancelled.
   */
  public static void onRemovalScheduled(LivingEntity target) {
    if (target.level().isClientSide) {
      return;
    }
    MinecraftServer server = target.getServer();
    if (server != null) {
      server.execute(() -> reconcile(target));
    }
  }

  public static void reconcile(LivingEntity target) {
    if (target.level().isClientSide || target.isRemoved()) {
      return;
    }

    reconcileDimensions(target);
    boolean hasEffect = isExiled(target);
    boolean hasController =
        EntityControlStateService.hasController(target, EntityControlStateService.Controller.EXILE);
    if (hasEffect && !hasController) {
      ensureManaged(target);
    } else if (!hasEffect && hasController) {
      EntityControlStateService.release(target, EntityControlStateService.Controller.EXILE);
      syncEffectRemovalToTracking(target);
    }
  }

  /** Reconciles a freshly available entity and republishes its current effect to nearby clients. */
  public static void reconcileAndSync(LivingEntity target) {
    reconcileDimensions(target);
    if (!target.level().isClientSide && !target.isRemoved() && isExiled(target)) {
      ensureManaged(target);
      syncEffectToTracking(target);
    } else {
      reconcile(target);
    }
  }

  public static void onEntityDestroyed(LivingEntity target) {
    EntityControlStateService.forget(target);
  }

  /** Keeps the effect-derived zero mob collision box synchronized on both logical sides. */
  public static void reconcileDimensions(LivingEntity target) {
    if (!target.isAddedToLevel() || target.isRemoved()) {
      return;
    }
    boolean shouldHaveZeroDimensions = isExiled(target) && !(target instanceof Player);
    boolean hasZeroDimensions = target.getBbWidth() == 0.0F && target.getBbHeight() == 0.0F;
    boolean restoring = !shouldHaveZeroDimensions && hasZeroDimensions;
    if (shouldHaveZeroDimensions == hasZeroDimensions) {
      return;
    }

    EntityDimensions previousDimensions =
        EntityDimensions.fixed(target.getBbWidth(), target.getBbHeight())
            .withEyeHeight(target.getEyeHeight());
    target.refreshDimensions();
    if (restoring && !target.level().isClientSide && target instanceof Player) {
      // Mob refresh already performs this clearance search. Player normally skips it, but an
      // exiled player may have moved into a block while its collision box was absent.
      target.fudgePositionAfterSizeChange(previousDimensions);
    }
  }

  public static boolean shouldCancelDamage(LivingEntity victim, DamageSource source) {
    if (isExiled(victim) || isExiledLiving(source.getEntity())) {
      return true;
    }

    Entity directEntity = source.getDirectEntity();
    if (isExiledLiving(directEntity)) {
      return true;
    }
    return directEntity instanceof Projectile projectile && isExiledLiving(projectile.getOwner());
  }

  public static void syncToObserver(ServerPlayer observer, Entity trackedEntity) {
    if (!(trackedEntity instanceof LivingEntity livingEntity)) {
      return;
    }
    MobEffectInstance effect = livingEntity.getEffect(EIDEffects.EXILE_EFFECT);
    if (effect != null) {
      observer.connection.send(
          new ClientboundUpdateMobEffectPacket(livingEntity.getId(), effect, false));
    }
  }

  private static boolean isExiledLiving(Entity entity) {
    return entity instanceof LivingEntity livingEntity && isExiled(livingEntity);
  }

  private static boolean acquireControl(LivingEntity target, boolean recoveringExistingEffect) {
    if (EntityControlStateService.hasController(
        target, EntityControlStateService.Controller.EXILE)) {
      return false;
    }
    if (recoveringExistingEffect) {
      EntityControlStateService.acquireRecovered(
          target, EntityControlStateService.Controller.EXILE);
    } else {
      EntityControlStateService.acquire(target, EntityControlStateService.Controller.EXILE);
    }
    return true;
  }

  private static void onControlAcquired(LivingEntity target) {
    if (target instanceof ServerPlayer player) {
      stopActiveDragonAbility(player);
      clearNearbyAggro(player);
    }
  }

  private static void stopActiveDragonAbility(ServerPlayer player) {
    if (!DragonStateProvider.isDragon(player)) {
      return;
    }
    MagicData magicData = MagicData.getData(player);
    if (magicData.isCasting()) {
      magicData.stopCasting(player);
    }
  }

  private static void clearNearbyAggro(ServerPlayer player) {
    if (!(player.level() instanceof ServerLevel level)) {
      return;
    }
    for (Mob mob :
        level.getEntitiesOfClass(
            Mob.class,
            player.getBoundingBox().inflate(AGGRO_CLEAR_RADIUS),
            mob -> mob.isAlive() && isAggressiveToward(mob, player))) {
      clearAggroToward(mob, player);
    }
  }

  private static boolean isAggressiveToward(Mob mob, ServerPlayer player) {
    Brain<?> brain = mob.getBrain();
    return mob.getTarget() == player
        || (brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
            && brain
                .getMemory(MemoryModuleType.ATTACK_TARGET)
                .filter(target -> target == player)
                .isPresent())
        || (brain.hasMemoryValue(MemoryModuleType.ANGRY_AT)
            && brain
                .getMemory(MemoryModuleType.ANGRY_AT)
                .filter(player.getUUID()::equals)
                .isPresent())
        || (brain.hasMemoryValue(MemoryModuleType.HURT_BY_ENTITY)
            && brain
                .getMemory(MemoryModuleType.HURT_BY_ENTITY)
                .filter(attacker -> attacker == player)
                .isPresent())
        || (mob instanceof NeutralMob neutralMob
            && player.getUUID().equals(neutralMob.getPersistentAngerTarget()));
  }

  private static void clearAggroToward(Mob mob, ServerPlayer player) {
    Brain<?> brain = mob.getBrain();
    boolean brainTargetsPlayer =
        brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
            && brain
                .getMemory(MemoryModuleType.ATTACK_TARGET)
                .filter(target -> target == player)
                .isPresent();
    boolean brainIsAngryAtPlayer =
        brain.hasMemoryValue(MemoryModuleType.ANGRY_AT)
            && brain
                .getMemory(MemoryModuleType.ANGRY_AT)
                .filter(player.getUUID()::equals)
                .isPresent();
    boolean brainWasHurtByPlayer =
        brain.hasMemoryValue(MemoryModuleType.HURT_BY_ENTITY)
            && brain
                .getMemory(MemoryModuleType.HURT_BY_ENTITY)
                .filter(attacker -> attacker == player)
                .isPresent();
    boolean persistentAngerAtPlayer =
        mob instanceof NeutralMob neutralMob
            && player.getUUID().equals(neutralMob.getPersistentAngerTarget());

    if (persistentAngerAtPlayer) {
      ((NeutralMob) mob).stopBeingAngry();
    } else if (mob.getTarget() == player) {
      mob.setTarget(null);
    }
    if (brainTargetsPlayer) {
      brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }
    if (brainIsAngryAtPlayer) {
      brain.eraseMemory(MemoryModuleType.ANGRY_AT);
    }
    if (brainWasHurtByPlayer) {
      brain.eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
      brain.eraseMemory(MemoryModuleType.HURT_BY);
    }
    if (mob.getLastHurtByMob() == player) {
      mob.setLastHurtByMob(null);
    }
  }

  private static void stopWorldInteraction(LivingEntity target) {
    if (target.isUsingItem()) {
      target.stopUsingItem();
    }
    // Dragon Survival implements a dragon's own inventory as a server-backed DragonContainer,
    // rather than player.inventoryMenu. Keep that personal inventory open while still closing
    // world containers such as chests when exile is active.
    if (target instanceof ServerPlayer player
        && player.containerMenu != player.inventoryMenu
        && !(player.containerMenu instanceof DragonContainer)) {
      player.closeContainer();
    }
  }

  private static void spawnPositionParticles(LivingEntity target) {
    if (!(target.level() instanceof ServerLevel level)
        || target.tickCount % PARTICLE_INTERVAL_TICKS != 0) {
      return;
    }

    // Exiled mobs use a zero-height collision box; players retain normal block collision so they
    // can walk and jump, while their entity collision is disabled by the collision Mixin.
    double sourceHeight =
        target instanceof Player
            ? target.getEyeHeight()
            : target.getType().getDimensions().height() * 0.85;
    double visualHeight = Math.max(0.35, sourceHeight * 0.62);
    double verticalSpread = Math.clamp(sourceHeight * 0.28, 0.18, 0.58);
    List<EntropyLivingProjectionEntity> projections = exileProjections(level, target);
    if (projections.isEmpty()) {
      emitExileFog(level, target.position().add(0.0, visualHeight, 0.0), verticalSpread);
      return;
    }
    for (EntropyLivingProjectionEntity projection : projections) {
      Vec3 position = projection.position().add(0.0, visualHeight, 0.0);
      emitExileFog(level, position, verticalSpread);
    }
  }

  private static void emitExileFog(ServerLevel level, Vec3 position, double verticalSpread) {
    level.sendParticles(
        ParticleTypes.SNOWFLAKE,
        position.x,
        position.y,
        position.z,
        2,
        0.22,
        verticalSpread,
        0.22,
        0.012);
    level.sendParticles(
        ParticleTypes.CLOUD,
        position.x,
        position.y,
        position.z,
        1,
        0.18,
        verticalSpread * 0.7,
        0.18,
        0.008);
    level.sendParticles(
        EXILE_FROST_DUST,
        position.x,
        position.y,
        position.z,
        1,
        0.2,
        verticalSpread * 0.85,
        0.2,
        0.006);
  }

  /**
   * Keeps three independently tracked visual carriers alive. Unlike the original render-event pass,
   * these carriers still enter the renderer when the exiled mob itself has a zero-sized collision
   * and culling box.
   */
  private static void ensureExileProjections(LivingEntity target) {
    if (!(target.level() instanceof ServerLevel level) || !isExiled(target)) {
      return;
    }

    boolean[] present = new boolean[3];
    List<EntropyLivingProjectionEntity> nearby = exileProjections(level, target);
    double forwardOffset;
    double sideOffset;
    double verticalOffset;
    if (nearby.isEmpty()) {
      double visualWidth =
          target instanceof Player ? target.getBbWidth() : target.getType().getDimensions().width();
      double visualHeight =
          target instanceof Player
              ? target.getEyeHeight()
              : target.getType().getDimensions().height() * 0.85;
      double separation = Math.clamp(visualWidth * 0.48, 0.52, 1.35);
      forwardOffset = separation * (0.85 + level.random.nextDouble() * 0.30);
      sideOffset =
          separation
              * (0.25 + level.random.nextDouble() * 0.35)
              * (level.random.nextBoolean() ? 1.0 : -1.0);
      verticalOffset =
          Math.clamp(visualHeight * 0.18, 0.18, 0.78)
              * (0.70 + level.random.nextDouble() * 0.30)
              * (level.random.nextBoolean() ? 1.0 : -1.0);
    } else {
      EntropyLivingProjectionEntity offsetSource = nearby.getFirst();
      forwardOffset = offsetSource.exileForwardOffset();
      sideOffset = offsetSource.exileSideOffset();
      verticalOffset = offsetSource.exileVerticalOffset();
    }
    for (EntropyLivingProjectionEntity projection : nearby) {
      present[projection.projectionIndex()] = true;
    }

    for (int index = 0; index < present.length; index++) {
      if (present[index]) {
        continue;
      }
      EntropyLivingProjectionEntity projection =
          EIDEntities.ENTROPY_LIVING_PROJECTION.get().create(level);
      if (projection != null) {
        projection.configureExile(target, index, forwardOffset, sideOffset, verticalOffset);
        level.addFreshEntity(projection);
      }
    }
  }

  private static List<EntropyLivingProjectionEntity> exileProjections(
      ServerLevel level, LivingEntity target) {
    return level.getEntitiesOfClass(
        EntropyLivingProjectionEntity.class,
        target.getBoundingBox().inflate(4.0),
        projection -> projection.isExileProjectionFor(target.getUUID()));
  }

  private static void syncEffectToTracking(LivingEntity target) {
    MobEffectInstance effect = target.getEffect(EIDEffects.EXILE_EFFECT);
    if (effect != null && target.level() instanceof ServerLevel level) {
      level
          .getChunkSource()
          .broadcastAndSend(
              target, new ClientboundUpdateMobEffectPacket(target.getId(), effect, false));
    }
  }

  private static void syncEffectRemovalToTracking(LivingEntity target) {
    if (target.level() instanceof ServerLevel level) {
      level
          .getChunkSource()
          .broadcastAndSend(
              target,
              new ClientboundRemoveMobEffectPacket(target.getId(), EIDEffects.EXILE_EFFECT));
    }
  }
}
