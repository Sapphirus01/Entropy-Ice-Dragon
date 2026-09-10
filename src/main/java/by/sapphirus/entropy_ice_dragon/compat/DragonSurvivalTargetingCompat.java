package by.sapphirus.entropy_ice_dragon.compat;

import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.targeting.TargetingMode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Isolates the TargetingMode signature change introduced in recent Dragon Survival 2.0.x. */
public final class DragonSurvivalTargetingCompat {
  private static final ResolvedMethod IS_ENTITY_RELEVANT = resolveIsEntityRelevant();

  private DragonSurvivalTargetingCompat() {}

  public static boolean isEntityRelevant(
      TargetingMode mode, ServerPlayer caster, Entity target, boolean harmful) {
    try {
      Object result =
          IS_ENTITY_RELEVANT.acceptsHarmfulFlag()
              ? IS_ENTITY_RELEVANT.method().invoke(mode, caster, target, harmful)
              : IS_ENTITY_RELEVANT.method().invoke(mode, caster, target);
      if (result instanceof Boolean relevant) {
        return relevant;
      }
      throw new IllegalStateException("Dragon Survival targeting returned a non-boolean result");
    } catch (IllegalAccessException exception) {
      throw new IllegalStateException("Cannot access Dragon Survival targeting API", exception);
    } catch (InvocationTargetException exception) {
      Throwable cause = exception.getCause();
      if (cause instanceof RuntimeException runtimeException) {
        throw runtimeException;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new IllegalStateException("Dragon Survival targeting API failed", cause);
    }
  }

  private static ResolvedMethod resolveIsEntityRelevant() {
    Method method = findMethod(ServerPlayer.class, true);
    if (method == null) {
      method = findMethod(Player.class, true);
    }
    if (method != null) {
      return new ResolvedMethod(method, true);
    }

    method = findMethod(ServerPlayer.class, false);
    if (method == null) {
      method = findMethod(Player.class, false);
    }
    if (method != null) {
      return new ResolvedMethod(method, false);
    }

    throw new IllegalStateException(
        "Unsupported Dragon Survival TargetingMode.isEntityRelevant signature");
  }

  private static Method findMethod(Class<?> playerType, boolean harmfulFlag) {
    try {
      return harmfulFlag
          ? TargetingMode.class.getMethod(
              "isEntityRelevant", playerType, Entity.class, boolean.class)
          : TargetingMode.class.getMethod("isEntityRelevant", playerType, Entity.class);
    } catch (NoSuchMethodException ignored) {
      return null;
    }
  }

  private record ResolvedMethod(Method method, boolean acceptsHarmfulFlag) {}
}
