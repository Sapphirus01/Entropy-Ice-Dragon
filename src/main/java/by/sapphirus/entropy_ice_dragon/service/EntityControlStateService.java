package by.sapphirus.entropy_ice_dragon.service;

import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Owns the persistent baseline and temporary control leases for entity properties shared by
 * multiple effects.
 */
public final class EntityControlStateService {
  public enum Controller {
    TIME_STOP,
    EXILE
  }

  private static final String STATE_TAG = "entropy_ice_dragon:entity_control";
  private static final String CONTROLLERS_TAG = "Controllers";
  private static final String ORIGINAL_NO_AI_TAG = "OriginalNoAi";
  private static final String ORIGINAL_NO_GRAVITY_TAG = "OriginalNoGravity";
  private static final String ORIGINAL_INVISIBLE_TAG = "OriginalInvisible";
  private static final String ORIGINAL_SILENT_TAG = "OriginalSilent";
  private static final String MANAGED_MOB_TAG = "ManagedMob";
  private static final String RECOVERED_WITH_SAFE_DEFAULTS_TAG = "RecoveredWithSafeDefaults";

  private static final String LEGACY_TIME_STOP_STATE_TAG = "entropy_ice_dragon:time_stop";
  private static final String LEGACY_ACTIVE_TAG = "Active";
  private static final String LEGACY_ORIGINAL_NO_AI_TAG = "OriginalNoAi";
  private static final String LEGACY_ORIGINAL_NO_GRAVITY_TAG = "OriginalNoGravity";

  private EntityControlStateService() {}

  public static void acquire(LivingEntity target, Controller controller) {
    acquire(target, controller, false);
  }

  /**
   * Rebuilds a missing lease for an effect that was already present when the entity was loaded. Old
   * time-stop state supplies an exact AI/gravity baseline when available. An old exile effect never
   * stored a baseline, so safe vanilla defaults are used for the properties it controlled.
   */
  public static void acquireRecovered(LivingEntity target, Controller controller) {
    acquire(target, controller, true);
  }

  private static void acquire(
      LivingEntity target, Controller controller, boolean recoveringExistingEffect) {
    if (target.level().isClientSide) {
      return;
    }

    CompoundTag persistentData = target.getPersistentData();
    CompoundTag state;
    if (!hasState(target)) {
      state = createBaseline(target, controller, recoveringExistingEffect);
    } else {
      state = persistentData.getCompound(STATE_TAG);
    }

    CompoundTag controllers = state.getCompound(CONTROLLERS_TAG);
    controllers.putBoolean(controllerKey(controller), true);
    state.put(CONTROLLERS_TAG, controllers);
    persistentData.put(STATE_TAG, state);
    maintain(target);
  }

  public static void release(LivingEntity target, Controller controller) {
    if (target.level().isClientSide || !hasState(target)) {
      return;
    }

    CompoundTag persistentData = target.getPersistentData();
    CompoundTag state = persistentData.getCompound(STATE_TAG);
    ensureSilentBaseline(state, target);
    CompoundTag controllers = state.getCompound(CONTROLLERS_TAG);
    if (!controllers.getBoolean(controllerKey(controller))) {
      return;
    }

    boolean controlledNoAiBefore = requiresNoAi(controllers, target);
    boolean controlledNoGravityBefore = requiresNoGravity(controllers, target);
    boolean controlledInvisibleBefore = hasExileController(controllers);
    boolean controlledSilentBefore = requiresSilent(controllers);

    controllers.remove(controllerKey(controller));
    state.put(CONTROLLERS_TAG, controllers);

    if (controlledNoAiBefore && !requiresNoAi(controllers, target) && target instanceof Mob mob) {
      mob.setNoAi(state.getBoolean(ORIGINAL_NO_AI_TAG));
    }
    if (controlledNoGravityBefore
        && !requiresNoGravity(controllers, target)
        && target instanceof Mob mob) {
      mob.setNoGravity(state.getBoolean(ORIGINAL_NO_GRAVITY_TAG));
    }
    if (controlledInvisibleBefore && !hasExileController(controllers)) {
      target.setInvisible(state.getBoolean(ORIGINAL_INVISIBLE_TAG));
    }
    if (controlledSilentBefore && !requiresSilent(controllers)) {
      target.setSilent(state.getBoolean(ORIGINAL_SILENT_TAG));
    }

    if (hasAnyController(controllers)) {
      persistentData.put(STATE_TAG, state);
      maintain(target);
    } else {
      persistentData.remove(STATE_TAG);
    }
  }

  public static void maintain(LivingEntity target) {
    if (target.level().isClientSide || !hasState(target)) {
      return;
    }

    CompoundTag state = target.getPersistentData().getCompound(STATE_TAG);
    ensureSilentBaseline(state, target);
    CompoundTag controllers = state.getCompound(CONTROLLERS_TAG);
    if (target instanceof Mob mob) {
      if (requiresNoAi(controllers, target)) {
        mob.setNoAi(true);
      }
      if (requiresNoGravity(controllers, target)) {
        mob.setNoGravity(true);
      }
      if (requiresZeroVelocity(controllers)) {
        mob.setJumping(false);
        mob.setDeltaMovement(0.0, 0.0, 0.0);
      }
    }
    if (hasExileController(controllers)) {
      // Exile's client render events suppress the original body. Keeping the synchronized
      // invisibility flag at its pre-exile value avoids racing that flag against projection
      // removal, and lets Dragon Survival render the replacement projections for dragon players.
      target.setInvisible(state.getBoolean(ORIGINAL_INVISIBLE_TAG));
    }
    if (requiresSilent(controllers)) {
      target.setSilent(true);
    }
  }

  public static boolean hasController(LivingEntity target, Controller controller) {
    return hasState(target)
        && target
            .getPersistentData()
            .getCompound(STATE_TAG)
            .getCompound(CONTROLLERS_TAG)
            .getBoolean(controllerKey(controller));
  }

  public static boolean originalNoAi(LivingEntity target) {
    return hasState(target)
        ? target.getPersistentData().getCompound(STATE_TAG).getBoolean(ORIGINAL_NO_AI_TAG)
        : target instanceof Mob mob && mob.isNoAi();
  }

  public static boolean originalNoGravity(LivingEntity target) {
    return hasState(target)
        ? target.getPersistentData().getCompound(STATE_TAG).getBoolean(ORIGINAL_NO_GRAVITY_TAG)
        : target.isNoGravity();
  }

  /** Preserves the original baseline when vanilla copies effects to a non-death player clone. */
  public static void copyForNonDeathClone(LivingEntity original, LivingEntity clone) {
    if (clone.level().isClientSide) {
      return;
    }
    if (hasState(original)) {
      clone
          .getPersistentData()
          .put(STATE_TAG, original.getPersistentData().getCompound(STATE_TAG).copy());
    } else {
      clone.getPersistentData().remove(STATE_TAG);
    }
  }

  /** Removes state for an entity that is being destroyed, without restoring a deleted object. */
  public static void forget(LivingEntity target) {
    if (!target.level().isClientSide) {
      target.getPersistentData().remove(STATE_TAG);
    }
  }

  private static CompoundTag createBaseline(
      LivingEntity target, Controller controller, boolean recoveringExistingEffect) {
    CompoundTag state = new CompoundTag();
    CompoundTag legacyTimeStop = target.getPersistentData().getCompound(LEGACY_TIME_STOP_STATE_TAG);
    boolean hasLegacyTimeStop = legacyTimeStop.getBoolean(LEGACY_ACTIVE_TAG);
    boolean useSafeDefaults = recoveringExistingEffect && !hasLegacyTimeStop;

    state.putBoolean(MANAGED_MOB_TAG, target instanceof Mob);
    state.putBoolean(
        ORIGINAL_NO_GRAVITY_TAG,
        hasLegacyTimeStop
            ? legacyTimeStop.getBoolean(LEGACY_ORIGINAL_NO_GRAVITY_TAG)
            : useSafeDefaults ? false : target.isNoGravity());
    state.putBoolean(
        ORIGINAL_INVISIBLE_TAG,
        recoveringExistingEffect && controller == Controller.EXILE ? false : target.isInvisible());
    state.putBoolean(ORIGINAL_SILENT_TAG, target.isSilent());
    if (target instanceof Mob mob) {
      state.putBoolean(
          ORIGINAL_NO_AI_TAG,
          hasLegacyTimeStop
              ? legacyTimeStop.getBoolean(LEGACY_ORIGINAL_NO_AI_TAG)
              : useSafeDefaults ? false : mob.isNoAi());
    }
    if (useSafeDefaults || (recoveringExistingEffect && controller == Controller.EXILE)) {
      state.putBoolean(RECOVERED_WITH_SAFE_DEFAULTS_TAG, true);
    }
    state.put(CONTROLLERS_TAG, new CompoundTag());
    return state;
  }

  private static boolean hasState(LivingEntity target) {
    return target.getPersistentData().contains(STATE_TAG, Tag.TAG_COMPOUND);
  }

  private static boolean requiresNoAi(CompoundTag controllers, LivingEntity target) {
    return target instanceof Mob
        && (hasController(controllers, Controller.TIME_STOP)
            || hasController(controllers, Controller.EXILE));
  }

  private static boolean requiresNoGravity(CompoundTag controllers, LivingEntity target) {
    return target instanceof Mob
        && (hasController(controllers, Controller.TIME_STOP)
            || hasController(controllers, Controller.EXILE));
  }

  private static boolean hasExileController(CompoundTag controllers) {
    return hasController(controllers, Controller.EXILE);
  }

  private static boolean requiresSilent(CompoundTag controllers) {
    return hasController(controllers, Controller.EXILE);
  }

  private static boolean requiresZeroVelocity(CompoundTag controllers) {
    return hasController(controllers, Controller.TIME_STOP)
        || hasController(controllers, Controller.EXILE);
  }

  private static boolean hasAnyController(CompoundTag controllers) {
    return hasController(controllers, Controller.TIME_STOP)
        || hasController(controllers, Controller.EXILE);
  }

  private static boolean hasController(CompoundTag controllers, Controller controller) {
    return controllers.getBoolean(controllerKey(controller));
  }

  /** Adds the sound baseline to control states written before silent became a leased property. */
  private static void ensureSilentBaseline(CompoundTag state, LivingEntity target) {
    if (!state.contains(ORIGINAL_SILENT_TAG, Tag.TAG_BYTE)) {
      state.putBoolean(ORIGINAL_SILENT_TAG, target.isSilent());
      target.getPersistentData().put(STATE_TAG, state);
    }
  }

  private static String controllerKey(Controller controller) {
    return controller.name().toLowerCase(Locale.ROOT);
  }
}
