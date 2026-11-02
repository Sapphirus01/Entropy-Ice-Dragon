package by.sapphirus.entropy_ice_dragon.compat;

import by.dragonsurvivalteam.dragonsurvival.common.handlers.magic.ManaHandler;
import by.dragonsurvivalteam.dragonsurvival.network.syncing.SyncMana;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/** Isolates the available-mana and SyncMana changes between Dragon Survival 2.0.51 and 2.0.72. */
public final class DragonSurvivalManaCompat {
  private static final Method AVAILABLE_MANA = findAvailableMana();
  private static final Constructor<SyncMana> SYNC_MANA = resolveSyncMana();

  private DragonSurvivalManaCompat() {}

  public static float availableMana(Player player) {
    MagicData magicData = MagicData.getData(player);
    if (AVAILABLE_MANA == null) {
      return Math.min(magicData.getCurrentMana(), ManaHandler.getMaxMana(player));
    }
    try {
      // Newer DS stores reserved mana inside currentMana; its public accessor subtracts it.
      return (float) AVAILABLE_MANA.invoke(magicData);
    } catch (InvocationTargetException exception) {
      throw propagateInvocation(exception);
    } catch (ReflectiveOperationException exception) {
      throw new IllegalStateException("Cannot access Dragon Survival available mana", exception);
    }
  }

  /** Publishes the server's complete mana value at the caller's existing synchronization point. */
  public static void syncCurrentMana(ServerPlayer player) {
    float currentMana = MagicData.getData(player).getCurrentMana();
    try {
      // On newer DS, false means a delta. Sending the full value therefore requires true.
      SyncMana payload =
          SYNC_MANA.getParameterCount() == 2
              ? SYNC_MANA.newInstance(currentMana, true)
              : SYNC_MANA.newInstance(currentMana);
      PacketDistributor.sendToPlayer(player, payload);
    } catch (InvocationTargetException exception) {
      throw propagateInvocation(exception);
    } catch (ReflectiveOperationException exception) {
      throw new IllegalStateException(
          "Cannot create Dragon Survival mana synchronization", exception);
    }
  }

  private static Method findAvailableMana() {
    try {
      return MagicData.class.getMethod("getAvailableMana");
    } catch (NoSuchMethodException ignored) {
      return null;
    }
  }

  private static Constructor<SyncMana> resolveSyncMana() {
    try {
      return SyncMana.class.getConstructor(float.class, boolean.class);
    } catch (NoSuchMethodException ignored) {
      try {
        return SyncMana.class.getConstructor(float.class);
      } catch (NoSuchMethodException exception) {
        throw new IllegalStateException(
            "Unsupported Dragon Survival SyncMana constructor", exception);
      }
    }
  }

  private static RuntimeException propagateInvocation(InvocationTargetException exception) {
    Throwable cause = exception.getCause();
    if (cause instanceof RuntimeException runtimeException) {
      return runtimeException;
    }
    if (cause instanceof Error error) {
      throw error;
    }
    return new IllegalStateException("Dragon Survival mana API failed", cause);
  }
}
