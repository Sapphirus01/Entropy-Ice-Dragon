package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.common.handlers.magic.ManaHandler;
import by.dragonsurvivalteam.dragonsurvival.network.syncing.SyncMana;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.network.EntropyMealVisualPayload;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Persistent, server-owned meal windows. Expended food is deliberately outside rewind snapshots.
 */
public final class EntropyFoodService {
  public static final String STATE_TAG = Entropy_ice_dragon.MODID + ":food_state";
  public static final float MAXIMUM_STORED_MANA = 12.0F;
  private static final int THERMAL_RECOVERY_TICKS = 40;
  private static final Map<String, FoodProfile> FOODS =
      Map.ofEntries(
          Map.entry("minecraft:ice", entropy(-1)),
          Map.entry("minecraft:packed_ice", entropy(-2)),
          Map.entry("minecraft:blue_ice", entropy(-4)),
          Map.entry("minecraft:snow", entropy(-1)),
          Map.entry("minecraft:snow_block", entropy(-2)),
          Map.entry(id("entropy_frost_berry"), entropy(-1)),
          Map.entry(id("entropy_ice_dragon_treat"), entropy(-4)),
          Map.entry(id("rift_pepper_skewer"), slowEntropy(0, 2, 160)),
          Map.entry(id("chaos_crystal_candy"), entropy(4)),
          Map.entry(id("void_berry_pie"), slowEntropy(0, 6, 240)),
          Map.entry(id("unstable_core_feast"), entropy(9)),
          Map.entry(id("ordered_snow_jelly"), slowEntropy(-1, -1, 80)),
          Map.entry(id("crystalline_mint_cake"), entropy(-4)),
          Map.entry(
              id("timeline_sorbet"),
              new FoodProfile(-6, 0, 0, 0, 0, 0, 0, 160, false, Protection.NONE, 0)),
          Map.entry(
              id("absolute_zero_platter"),
              new FoodProfile(-10, 0, 0, 0, 0, 0, 0, 0, true, Protection.NONE, 0)),
          Map.entry(
              id("mana_frost_cookie"),
              new FoodProfile(0, 0, 0, 3, 0, 0, 0, 0, false, Protection.NONE, 0)),
          Map.entry(
              id("arcane_ice_pudding"),
              new FoodProfile(0, 0, 0, 0, 7, 200, 0, 0, false, Protection.NONE, 0)),
          Map.entry(
              id("condensed_mana_ice_crystal"),
              new FoodProfile(0, 0, 0, 0, 0, 0, 12, 0, false, Protection.NONE, 0)),
          Map.entry(id("core_stabilizer_tart"), protection(Protection.CORE_STABILITY, 2400)),
          Map.entry(id("thermal_seal_jelly"), protection(Protection.THERMAL_SEAL, 3600)),
          Map.entry(
              id("golden_scale_crisp"),
              new FoodProfile(-2, 0, 0, 0, 0, 0, 0, 0, false, Protection.CRYSTAL_SHELL, 80)),
          Map.entry(id("frost_berry_fish"), slowEntropy(-2, -2, 160)),
          Map.entry(
              id("echo_marrow_soup"),
              new FoodProfile(0, 0, 0, 0, 6, 200, 4, 0, false, Protection.NONE, 0)),
          Map.entry(id("dual_phase_cup"), slowEntropy(0, 4, 160)));

  private EntropyFoodService() {}

  public static FoodProfile profile(String itemId) {
    return FOODS.get(itemId);
  }

  /** The cup takes its direction from actual body entropy at the moment it is eaten. */
  public static FoodProfile profile(Player player, String itemId) {
    if (id("dual_phase_cup").equals(itemId) && player != null) {
      return slowEntropy(0, EntropyAttachmentHandler.getEntropy(player) < 10 ? 4 : -4, 160);
    }
    return profile(itemId);
  }

  public static boolean consume(Player player, String itemId) {
    FoodProfile food = profile(player, itemId);
    if (food == null || !canAdvance(player)) {
      return false;
    }
    CompoundTag state = state(player);
    // Capture the current phase before this meal reduces the dragon's body entropy.
    if (food.breathLockTicks() > 0) {
      state.putDouble("breathEntropy", EntropyAttachmentHandler.getEntropy(player));
      state.putInt("breathTicks", food.breathLockTicks());
    }
    if (food.immediateEntropy() != 0) {
      double actual =
          EntropyAttachmentHandler.addEntropy(player, food.immediateEntropy()).actualDelta();
      if (food.crystallizes()) {
        EntropyIceStackService.addStacks(player, (int) Math.floor(Math.max(0.0, -actual) / 2.0));
      }
    }
    if (food.entropyTicks() > 0) {
      state.putDouble("entropy", food.slowEntropy());
      state.putInt("entropyTicks", food.entropyTicks());
    }
    if (food.immediateMana() > 0) {
      restoreMana(player, food.immediateMana(), true);
    }
    if (food.manaTicks() > 0) {
      state.putFloat("mana", food.slowMana());
      state.putInt("manaTicks", food.manaTicks());
    }
    if (food.storedMana() > 0) {
      state.putFloat("storedMana", Math.min(MAXIMUM_STORED_MANA, food.storedMana()));
    }
    if (food.protection() == Protection.CORE_STABILITY) {
      player.addEffect(
          new MobEffectInstance(EIDEffects.CORE_STABILITY_EFFECT, food.protectionTicks()));
      EntropyCoreService.stabilize(player);
      state.putBoolean("coreWarned", false);
    } else if (food.protection() == Protection.THERMAL_SEAL) {
      player.addEffect(
          new MobEffectInstance(EIDEffects.THERMAL_SEAL_EFFECT, food.protectionTicks()));
      state.putBoolean("sealWarned", false);
      state.putBoolean("sealed", true);
      state.putInt("thermalRecovery", 0);
    } else if (food.protection() == Protection.CRYSTAL_SHELL) {
      player.addEffect(
          new MobEffectInstance(EIDEffects.RESIDUAL_SHELL_EFFECT, food.protectionTicks()));
    }
    save(player, state);
    // The already captured profile is authoritative even if this meal crossed a phase boundary.
    PacketDistributor.sendToPlayersTrackingEntityAndSelf(
        player,
        new EntropyMealVisualPayload(
            player.getId(),
            player.getUUID(),
            player.level().dimension().location(),
            EntropyMealVisualPayload.MealTone.forFood(food)));
    return true;
  }

  public static void tick(Player player) {
    if (player.level().isClientSide) {
      return;
    }
    if (!player.isAlive() || PlayerUtil.playerIsNotEntropyIceDragon(player)) {
      clear(player);
      return;
    }
    if (player.isSpectator()) {
      return;
    }
    CompoundTag state = state(player);
    int entropyTicks = Math.clamp(state.getInt("entropyTicks"), 0, 240);
    if (entropyTicks > 0) {
      double remaining = finite(state.getDouble("entropy"), -20, 20);
      double portion = remaining / entropyTicks;
      EntropyAttachmentHandler.addEntropy(player, portion);
      state.putDouble("entropy", entropyTicks == 1 ? 0 : remaining - portion);
      state.putInt("entropyTicks", entropyTicks - 1);
    }
    int manaTicks = Math.clamp(state.getInt("manaTicks"), 0, 200);
    if (manaTicks > 0) {
      float remaining = (float) finite(state.getFloat("mana"), 0, 20);
      float portion = remaining / manaTicks;
      restoreMana(player, portion, manaTicks == 1 || player.tickCount % 20 == 0);
      state.putFloat("mana", manaTicks == 1 ? 0 : remaining - portion);
      state.putInt("manaTicks", manaTicks - 1);
    }
    state.putInt("breathTicks", Math.max(0, Math.min(160, state.getInt("breathTicks")) - 1));
    warnBeforeExpiry(
        player, state, "coreWarned", player.getEffect(EIDEffects.CORE_STABILITY_EFFECT), "core");
    warnBeforeExpiry(
        player, state, "sealWarned", player.getEffect(EIDEffects.THERMAL_SEAL_EFFECT), "seal");
    boolean sealed = player.hasEffect(EIDEffects.THERMAL_SEAL_EFFECT);
    if (sealed) {
      state.putInt("thermalRecovery", 0);
    } else if (state.getBoolean("sealed")) {
      state.putInt("thermalRecovery", THERMAL_RECOVERY_TICKS);
    } else {
      state.putInt(
          "thermalRecovery",
          Math.max(0, Math.min(THERMAL_RECOVERY_TICKS, state.getInt("thermalRecovery")) - 1));
    }
    state.putBoolean("sealed", sealed);
    save(player, state);
  }

  public static double remainingEntropy(Player player) {
    return finite(state(player).getDouble("entropy"), -20, 20);
  }

  public static float remainingMana(Player player) {
    return (float) finite(state(player).getFloat("mana"), 0, 20);
  }

  public static float storedMana(Player player) {
    return (float) finite(state(player).getFloat("storedMana"), 0, MAXIMUM_STORED_MANA);
  }

  public static int breathLockTicks(Player player) {
    return Math.clamp(state(player).getInt("breathTicks"), 0, 160);
  }

  public static double breathEntropy(Player player, double actual) {
    return breathLockTicks(player) > 0
        ? EntropyAttachmentHandler.clamp(state(player).getDouble("breathEntropy"))
        : EntropyAttachmentHandler.clamp(actual);
  }

  public static float previewInitialCost(Player player, float cost) {
    float validCost = Float.isFinite(cost) ? Math.max(0, cost) : 0;
    return PlayerUtil.playerIsEntropyIceDragon(player)
        ? Math.max(0, validCost - storedMana(player))
        : validCost;
  }

  /** Returns the remaining amount to charge to Dragon Survival; never spends on client previews. */
  public static float consumeStoredMana(Player player, float cost) {
    float validCost = Float.isFinite(cost) ? Math.max(0, cost) : 0;
    if (!canAdvance(player)) {
      return validCost;
    }
    float remainingCost = previewInitialCost(player, validCost);
    CompoundTag state = state(player);
    state.putFloat("storedMana", Math.max(0, storedMana(player) - (validCost - remainingCost)));
    save(player, state);
    return remainingCost;
  }

  public static double thermalRecoveryMultiplier(Player player) {
    if (player.hasEffect(EIDEffects.THERMAL_SEAL_EFFECT) || state(player).getBoolean("sealed")) {
      return 0;
    }
    int remaining = Math.clamp(state(player).getInt("thermalRecovery"), 0, THERMAL_RECOVERY_TICKS);
    return EntropyExperienceMath.smoothstep(
        0, THERMAL_RECOVERY_TICKS, THERMAL_RECOVERY_TICKS - remaining);
  }

  public static void installClientView(
      Player player,
      double entropy,
      float mana,
      float stored,
      int breathTicks,
      double breathEntropy) {
    if (!player.level().isClientSide) {
      return;
    }
    CompoundTag state = state(player);
    state.putDouble("entropy", finite(entropy, -20, 20));
    state.putFloat("mana", (float) finite(mana, 0, 20));
    state.putFloat("storedMana", (float) finite(stored, 0, MAXIMUM_STORED_MANA));
    state.putInt("breathTicks", Math.clamp(breathTicks, 0, 160));
    state.putDouble("breathEntropy", EntropyAttachmentHandler.clamp(breathEntropy));
    save(player, state);
  }

  /** Public phase only, for observers tracking the dragon; does not expose meal reserves. */
  public static void installClientBreathView(Player player, int ticks, double entropy) {
    if (!player.level().isClientSide) {
      return;
    }
    CompoundTag state = state(player);
    state.putInt("breathTicks", Math.clamp(ticks, 0, 160));
    state.putDouble("breathEntropy", EntropyAttachmentHandler.clamp(entropy));
    save(player, state);
  }

  public static void clear(Player player) {
    player.getPersistentData().remove(STATE_TAG);
    if (!player.level().isClientSide) {
      player.removeEffect(EIDEffects.CORE_STABILITY_EFFECT);
      player.removeEffect(EIDEffects.THERMAL_SEAL_EFFECT);
    }
  }

  public static void copy(Player original, Player clone) {
    if (!clone.level().isClientSide) {
      clone.getPersistentData().put(STATE_TAG, state(original).copy());
    }
  }

  private static boolean canAdvance(Player player) {
    return !player.level().isClientSide
        && player.isAlive()
        && !player.isSpectator()
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  private static void warnBeforeExpiry(
      Player player, CompoundTag state, String key, MobEffectInstance effect, String name) {
    if (effect == null || effect.getDuration() > 100 || effect.isInfiniteDuration()) {
      state.putBoolean(key, false);
    } else if (!state.getBoolean(key)) {
      player.displayClientMessage(
          Component.translatable("message.entropy_ice_dragon.food." + name + "_ending"), true);
      state.putBoolean(key, true);
    }
  }

  private static void restoreMana(Player player, float amount, boolean sync) {
    ManaHandler.replenishMana(player, amount);
    if (sync && player instanceof ServerPlayer serverPlayer) {
      PacketDistributor.sendToPlayer(
          serverPlayer, new SyncMana(MagicData.getData(player).getCurrentMana()));
    }
  }

  private static CompoundTag state(Player player) {
    return player.getPersistentData().getCompound(STATE_TAG);
  }

  private static void save(Player player, CompoundTag state) {
    player.getPersistentData().put(STATE_TAG, state);
  }

  private static double finite(double value, double minimum, double maximum) {
    return Double.isFinite(value) ? Math.clamp(value, minimum, maximum) : 0;
  }

  private static String id(String path) {
    return Entropy_ice_dragon.MODID + ":" + path;
  }

  private static FoodProfile entropy(double amount) {
    return slowEntropy(amount, 0, 0);
  }

  private static FoodProfile slowEntropy(double immediate, double slow, int ticks) {
    return new FoodProfile(immediate, slow, ticks, 0, 0, 0, 0, 0, false, Protection.NONE, 0);
  }

  private static FoodProfile protection(Protection protection, int ticks) {
    return new FoodProfile(0, 0, 0, 0, 0, 0, 0, 0, false, protection, ticks);
  }

  public enum Protection {
    NONE,
    CORE_STABILITY,
    THERMAL_SEAL,
    CRYSTAL_SHELL
  }

  /** Single source for consumption and predictive item tooltips. Durations are game ticks. */
  public record FoodProfile(
      double immediateEntropy,
      double slowEntropy,
      int entropyTicks,
      float immediateMana,
      float slowMana,
      int manaTicks,
      float storedMana,
      int breathLockTicks,
      boolean crystallizes,
      Protection protection,
      int protectionTicks) {}
}
