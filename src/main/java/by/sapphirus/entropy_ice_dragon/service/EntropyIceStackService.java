package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** Converts the entropy-ice effect amplifier to and from player-facing stack counts. */
public final class EntropyIceStackService {
  private static final int INFINITE_DURATION = -1;
  private static final boolean AMBIENT = false;
  private static final boolean SHOW_PARTICLES = true;
  private static final boolean SHOW_ICON = true;

  private EntropyIceStackService() {}

  public static int getStacks(LivingEntity entity) {
    MobEffectInstance instance = entity.getEffect(EIDEffects.ENTROPY_ICE_EFFECT);
    if (instance == null) {
      return 0;
    }
    return instance.getAmplifier() == Integer.MAX_VALUE
        ? Integer.MAX_VALUE
        : Math.max(0, instance.getAmplifier() + 1);
  }

  public static boolean hasAtLeast(LivingEntity entity, int stacks) {
    return stacks >= 0 && getStacks(entity) >= stacks;
  }

  public static int setStacks(LivingEntity entity, int stacks) {
    int normalizedStacks = Math.clamp(stacks, 0, getMaximumStacks());
    if (entity.level().isClientSide) {
      return getStacks(entity);
    }

    if (normalizedStacks == getStacks(entity)) {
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
    setStacks(entity, getStacks(entity) - stacks);
    return true;
  }

  public static int clearStacks(LivingEntity entity) {
    int previousStacks = getStacks(entity);
    setStacks(entity, 0);
    return previousStacks;
  }

  /** No gameplay maximum is currently specified; this only protects integer arithmetic. */
  public static int getMaximumStacks() {
    return Integer.MAX_VALUE;
  }
}
