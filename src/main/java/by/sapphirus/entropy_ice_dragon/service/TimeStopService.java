package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler.EntropyRange;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/** Server-authoritative application and restoration for the reusable time-stop effect. */
public final class TimeStopService {
  private static final String STATE_TAG = "entropy_ice_dragon:time_stop";
  private static final String ACTIVE_TAG = "Active";
  private static final String ORIGINAL_GLOWING_TAG = "OriginalGlowing";
  private static final String HAS_ORIGINAL_TEAM_TAG = "HasOriginalTeam";
  private static final String ORIGINAL_TEAM_TAG = "OriginalTeam";
  private static final String ORIGINAL_NO_AI_TAG = "OriginalNoAi";
  private static final String ORIGINAL_NO_GRAVITY_TAG = "OriginalNoGravity";
  private static final String MANAGED_MOB_TAG = "ManagedMob";
  private static final String HAD_TIME_STOP_TAG = "HadTimeStop";
  private static final String ENTROPY_RANGE_TAG = "EntropyRange";

  private static final String LOW_TEAM = "eid_ts_low";
  private static final String MEDIUM_TEAM = "eid_ts_mid";
  private static final String HIGH_TEAM = "eid_ts_high";
  private static final String LEGACY_TEAM = "eid_time_stop_glow";

  private TimeStopService() {}

  public static void apply(
      LivingEntity target, int durationTicks, int skillLevel, EntropyRange entropyRange) {
    if (target.level().isClientSide) {
      return;
    }

    int clampedDuration = Math.max(1, durationTicks);
    int clampedSkillLevel = Math.clamp(skillLevel, 1, 4);
    EntropyRange safeRange = entropyRange == null ? EntropyRange.LOW : entropyRange;
    takeControl(target, safeRange, true, false);
    boolean applied =
        target.addEffect(
            new MobEffectInstance(
                EIDEffects.TIME_STOP_EFFECT, clampedDuration, clampedSkillLevel - 1));
    if (!applied && !target.hasEffect(EIDEffects.TIME_STOP_EFFECT)) {
      cleanup(target);
    }
  }

  /** Covers commands and legacy callers that apply the effect without using {@link #apply}. */
  public static void ensureManaged(LivingEntity target) {
    if (target.level().isClientSide) {
      return;
    }
    boolean missingMobControl =
        target instanceof Mob
            && !EntityControlStateService.hasController(
                target, EntityControlStateService.Controller.TIME_STOP);
    if (!hasManagedState(target) || missingMobControl) {
      takeControl(target, EntropyRange.LOW, false, true);
    } else if (target instanceof Mob) {
      EntityControlStateService.maintain(target);
    }
  }

  /** Used by {@link by.sapphirus.entropy_ice_dragon.effect.TimeStopEffect#onEffectStarted}. */
  public static void onEffectStarted(LivingEntity target) {
    if (!target.level().isClientSide) {
      takeControl(target, EntropyRange.LOW, false, false);
    }
  }

  public static void onRemovalScheduled(LivingEntity target) {
    if (target.level().isClientSide) {
      return;
    }
    var server = target.getServer();
    if (server != null) {
      server.execute(() -> reconcile(target));
    }
  }

  public static void reconcile(LivingEntity target) {
    if (target.level().isClientSide || target.isRemoved()) {
      return;
    }
    boolean missingMobControl =
        target instanceof Mob
            && !EntityControlStateService.hasController(
                target, EntityControlStateService.Controller.TIME_STOP);
    if (target.hasEffect(EIDEffects.TIME_STOP_EFFECT)
        && (!hasManagedState(target) || missingMobControl)) {
      ensureManaged(target);
    } else if (!target.hasEffect(EIDEffects.TIME_STOP_EFFECT)
        && (hasManagedState(target)
            || EntityControlStateService.hasController(
                target, EntityControlStateService.Controller.TIME_STOP))) {
      cleanup(target);
    }
  }

  public static void cleanup(LivingEntity target) {
    if (target.level().isClientSide) {
      return;
    }

    if (target instanceof Mob
        && hasManagedState(target)
        && !EntityControlStateService.hasController(
            target, EntityControlStateService.Controller.TIME_STOP)) {
      EntityControlStateService.acquireRecovered(
          target, EntityControlStateService.Controller.TIME_STOP);
    }

    restoreVisualState(target);
    EntityControlStateService.release(target, EntityControlStateService.Controller.TIME_STOP);
  }

  public static void onEntityDestroyed(LivingEntity target) {
    if (target.level().isClientSide) {
      return;
    }
    restoreVisualState(target, false);
    EntityControlStateService.forget(target);
  }

  private static void restoreVisualState(LivingEntity target) {
    restoreVisualState(target, true);
  }

  private static void restoreVisualState(LivingEntity target, boolean restoreEntityGlowing) {
    if (!hasManagedState(target)) {
      return;
    }

    CompoundTag persistentData = target.getPersistentData();
    CompoundTag state = persistentData.getCompound(STATE_TAG);
    Scoreboard scoreboard = target.level().getScoreboard();
    String scoreboardName = target.getScoreboardName();
    PlayerTeam currentTeam = scoreboard.getPlayersTeam(scoreboardName);

    if (isManagedTeam(currentTeam)) {
      boolean hasOriginalTeam =
          state.getBoolean(HAS_ORIGINAL_TEAM_TAG)
              || state.contains(ORIGINAL_TEAM_TAG, Tag.TAG_STRING);
      if (hasOriginalTeam) {
        PlayerTeam originalTeam = scoreboard.getPlayerTeam(state.getString(ORIGINAL_TEAM_TAG));
        if (originalTeam != null) {
          scoreboard.addPlayerToTeam(scoreboardName, originalTeam);
        } else {
          scoreboard.removePlayerFromTeam(scoreboardName, currentTeam);
        }
      } else {
        scoreboard.removePlayerFromTeam(scoreboardName, currentTeam);
      }
    }

    if (restoreEntityGlowing) {
      target.setGlowingTag(state.getBoolean(ORIGINAL_GLOWING_TAG));
    }
    persistentData.remove(STATE_TAG);
  }

  private static void takeControl(
      LivingEntity target,
      EntropyRange entropyRange,
      boolean updateRange,
      boolean recoveringExistingEffect) {
    CompoundTag persistentData = target.getPersistentData();
    CompoundTag state;
    boolean hadManagedState = hasManagedState(target);
    if (target instanceof Mob) {
      if (recoveringExistingEffect || hadManagedState) {
        EntityControlStateService.acquireRecovered(
            target, EntityControlStateService.Controller.TIME_STOP);
      } else {
        EntityControlStateService.acquire(target, EntityControlStateService.Controller.TIME_STOP);
      }
    }

    if (!hadManagedState) {
      state = new CompoundTag();
      Scoreboard scoreboard = target.level().getScoreboard();
      PlayerTeam originalTeam = scoreboard.getPlayersTeam(target.getScoreboardName());
      boolean managedOrLegacyTeam =
          originalTeam != null
              && (LEGACY_TEAM.equals(originalTeam.getName()) || isManagedTeam(originalTeam));

      state.putBoolean(ACTIVE_TAG, true);
      state.putBoolean(
          ORIGINAL_GLOWING_TAG,
          recoveringExistingEffect && managedOrLegacyTeam ? false : target.hasGlowingTag());
      state.putBoolean(HAS_ORIGINAL_TEAM_TAG, originalTeam != null && !managedOrLegacyTeam);
      if (originalTeam != null && !managedOrLegacyTeam) {
        state.putString(ORIGINAL_TEAM_TAG, originalTeam.getName());
      }
      state.putBoolean(
          ORIGINAL_NO_GRAVITY_TAG, EntityControlStateService.originalNoGravity(target));
      state.putBoolean(HAD_TIME_STOP_TAG, target.hasEffect(EIDEffects.TIME_STOP_EFFECT));
      state.putBoolean(MANAGED_MOB_TAG, target instanceof Mob);
      if (target instanceof Mob) {
        state.putBoolean(ORIGINAL_NO_AI_TAG, EntityControlStateService.originalNoAi(target));
      }
    } else {
      state = persistentData.getCompound(STATE_TAG);
    }

    if (updateRange || !state.contains(ENTROPY_RANGE_TAG, Tag.TAG_STRING)) {
      state.putString(ENTROPY_RANGE_TAG, entropyRange.name());
    }
    persistentData.put(STATE_TAG, state);
    moveToManagedTeam(target, readRange(state));
    target.setGlowingTag(true);
    if (target instanceof Mob) {
      EntityControlStateService.maintain(target);
    }
  }

  public static boolean hasManagedState(LivingEntity target) {
    CompoundTag persistentData = target.getPersistentData();
    return persistentData.contains(STATE_TAG, Tag.TAG_COMPOUND)
        && persistentData.getCompound(STATE_TAG).getBoolean(ACTIVE_TAG);
  }

  /** Preserves glow, team, and range baselines when effects move to a non-death player clone. */
  public static void copyForNonDeathClone(LivingEntity original, LivingEntity clone) {
    if (clone.level().isClientSide) {
      return;
    }
    if (hasManagedState(original)) {
      clone
          .getPersistentData()
          .put(STATE_TAG, original.getPersistentData().getCompound(STATE_TAG).copy());
    } else {
      clone.getPersistentData().remove(STATE_TAG);
    }
  }

  private static void moveToManagedTeam(LivingEntity target, EntropyRange entropyRange) {
    Scoreboard scoreboard = target.level().getScoreboard();
    String teamName = teamName(entropyRange);
    PlayerTeam team = scoreboard.getPlayerTeam(teamName);
    if (team == null) {
      team = scoreboard.addPlayerTeam(teamName);
    }
    team.setColor(teamColor(entropyRange));
    scoreboard.addPlayerToTeam(target.getScoreboardName(), team);
  }

  private static EntropyRange readRange(CompoundTag state) {
    try {
      return EntropyRange.valueOf(state.getString(ENTROPY_RANGE_TAG));
    } catch (IllegalArgumentException ignored) {
      return EntropyRange.LOW;
    }
  }

  private static String teamName(EntropyRange entropyRange) {
    return switch (entropyRange) {
      case LOW -> LOW_TEAM;
      case NORMAL -> MEDIUM_TEAM;
      case ABOVE_CORE -> HIGH_TEAM;
    };
  }

  private static ChatFormatting teamColor(EntropyRange entropyRange) {
    return switch (entropyRange) {
      case LOW -> ChatFormatting.AQUA;
      case NORMAL -> ChatFormatting.BLUE;
      case ABOVE_CORE -> ChatFormatting.DARK_PURPLE;
    };
  }

  private static boolean isManagedTeam(PlayerTeam team) {
    if (team == null) {
      return false;
    }
    return LOW_TEAM.equals(team.getName())
        || MEDIUM_TEAM.equals(team.getName())
        || HIGH_TEAM.equals(team.getName())
        || LEGACY_TEAM.equals(team.getName());
  }
}
