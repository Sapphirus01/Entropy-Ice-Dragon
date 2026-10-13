package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Converts the entropy-ice effect amplifier to and from player-facing stack counts. */
public final class EntropyIceStackService {
  public static final int MAXIMUM_STACKS = 20;

  private static final int INFINITE_DURATION = -1;
  private static final boolean AMBIENT = false;
  private static final boolean SHOW_PARTICLES = true;
  private static final boolean SHOW_ICON = true;

  private EntropyIceStackService() {}

  public static int getStacks(LivingEntity entity) {
    return clampStacks(getRawStacks(entity));
  }

  private static int getRawStacks(LivingEntity entity) {
    return getRawStacks(entity.getEffect(EIDEffects.ENTROPY_ICE_EFFECT));
  }

  private static int getRawStacks(MobEffectInstance instance) {
    if (instance == null) {
      return 0;
    }
    return instance.getAmplifier() == Integer.MAX_VALUE
        ? Integer.MAX_VALUE
        : Math.max(0, instance.getAmplifier() + 1);
  }

  public static int clampStacks(int stacks) {
    return Math.clamp(stacks, 0, getMaximumStacks());
  }

  /** Replaces a legacy over-limit effect on the logical server without touching normal stacks. */
  public static int normalizeStacks(LivingEntity entity) {
    int rawStacks = getRawStacks(entity);
    int normalizedStacks = clampStacks(rawStacks);
    if (entity.level().isClientSide || rawStacks == normalizedStacks) {
      return normalizedStacks;
    }
    return setStacks(entity, normalizedStacks);
  }

  /** Restores an archived entropy-ice effect through the same bounded stack conversion. */
  public static int restoreStacksFromEffect(LivingEntity entity, MobEffectInstance archivedEffect) {
    if (archivedEffect == null || !archivedEffect.is(EIDEffects.ENTROPY_ICE_EFFECT)) {
      return getStacks(entity);
    }
    return setStacks(entity, getRawStacks(archivedEffect));
  }

  /** Copies an effect for persistent storage, bounding legacy entropy-ice amplifiers. */
  public static MobEffectInstance copyForStorage(MobEffectInstance effect) {
    if (effect == null || !effect.is(EIDEffects.ENTROPY_ICE_EFFECT)) {
      return effect == null ? null : new MobEffectInstance(effect);
    }

    int rawStacks = getRawStacks(effect);
    int normalizedStacks = clampStacks(rawStacks);
    if (normalizedStacks == rawStacks) {
      return new MobEffectInstance(effect);
    }
    return new MobEffectInstance(
        effect.getEffect(),
        effect.getDuration(),
        normalizedStacks - 1,
        effect.isAmbient(),
        effect.isVisible(),
        effect.showIcon());
  }

  public static boolean hasAtLeast(LivingEntity entity, int stacks) {
    return stacks >= 0 && getStacks(entity) >= stacks;
  }

  public static int setStacks(LivingEntity entity, int stacks) {
    int normalizedStacks = clampStacks(stacks);
    if (entity.level().isClientSide) {
      return getStacks(entity);
    }

    if (normalizedStacks == getRawStacks(entity)) {
      return normalizedStacks;
    }

    if (normalizedStacks == 0) {
      entity.removeEffect(EIDEffects.ENTROPY_ICE_EFFECT);
    } else {
      MobEffectInstance updatedEffect =
          new MobEffectInstance(
              EIDEffects.ENTROPY_ICE_EFFECT,
              INFINITE_DURATION,
              normalizedStacks - 1,
              AMBIENT,
              SHOW_PARTICLES,
              SHOW_ICON);
      if (entity.hasEffect(EIDEffects.ENTROPY_ICE_EFFECT)) {
        // Keep the max-health modifier present until the replacement is ready, avoiding a health
        // clamp.
        entity.forceAddEffect(updatedEffect, null);
      } else {
        entity.addEffect(updatedEffect);
      }
    }
    return normalizedStacks;
  }

  public static int addStacks(LivingEntity entity, int stacks) {
    long requested = (long) getStacks(entity) + stacks;
    int normalized = (int) Math.clamp(requested, 0L, (long) getMaximumStacks());
    return setStacks(entity, normalized);
  }

  public static boolean consumeStacks(LivingEntity entity, int stacks) {
    if (entity.level().isClientSide || stacks < 0 || !hasAtLeast(entity, stacks)) {
      return false;
    }
    if (stacks == 0) {
      return true;
    }
    int previous = getStacks(entity);
    setStacks(entity, previous - stacks);
    if (previous == stacks && entity instanceof Player player) {
      EntropyTransitionService.leaveShell(player, stacks);
    }
    return true;
  }

  public static int clearStacks(LivingEntity entity) {
    int previousStacks = getStacks(entity);
    setStacks(entity, 0);
    if (entity instanceof Player player) {
      EntropyTransitionService.leaveShell(player, previousStacks);
    }
    return previousStacks;
  }

  public static int getMaximumStacks() {
    return MAXIMUM_STACKS;
  }
}
