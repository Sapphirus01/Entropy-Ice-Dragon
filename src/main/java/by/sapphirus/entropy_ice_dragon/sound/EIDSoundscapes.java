package by.sapphirus.entropy_ice_dragon.sound;

import by.sapphirus.entropy_ice_dragon.service.EntropyIceAreaService.EntropyBand;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Layered, positional skill sounds built primarily from vanilla sound events. */
public final class EIDSoundscapes {
  private EIDSoundscapes() {}

  public static void playIcicleGeneration(Level level, Vec3 position, boolean chaos) {
    float pitch = chaos ? 0.76F : 1.18F;
    play(level, position, EIDSounds.ENTROPY_ICICLE_GENERATION.get(), 0.9F, pitch);
    play(level, position, SoundEvents.AMETHYST_CLUSTER_PLACE, 0.7F, pitch * 1.18F);
    play(level, position, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.55F, pitch * 0.94F);
  }

  public static void playIcicleShoot(
      Level level, Vec3 position, boolean chaos, float pitchVariation) {
    float pitch = pitchVariation * (chaos ? 0.82F : 1.08F);
    play(level, position, EIDSounds.ENTROPY_ICICLE_SHOOT.get(), 1.1F, pitch);
    play(level, position, SoundEvents.SNOWBALL_THROW, 0.82F, pitch * 1.08F);
    play(level, position, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5F, pitch * (chaos ? 0.9F : 1.35F));
  }

  public static void playIcicleHit(Level level, Vec3 position, boolean chaos) {
    float pitch = chaos ? 0.76F : 1.12F;
    play(level, position, EIDSounds.ENTROPY_ICICLE_HIT.get(), chaos ? 0.78F : 0.72F, pitch);
    play(level, position, SoundEvents.GLASS_BREAK, 0.58F, pitch * (chaos ? 0.82F : 1.18F));
    play(
        level,
        position,
        chaos ? SoundEvents.AMETHYST_CLUSTER_BREAK : SoundEvents.AMETHYST_CLUSTER_HIT,
        chaos ? 0.64F : 0.5F,
        pitch * (chaos ? 0.82F : 1.32F));
  }

  public static void playOrderMissileLaunch(Level level, Vec3 position, boolean highEntropy) {
    float pitch = highEntropy ? 0.82F : 1.0F;
    play(level, position, EIDSounds.ENTROPY_ORDER_MISSILE_LAUNCH.get(), 0.95F, pitch);
    play(level, position, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.55F, pitch * 1.24F);
    play(level, position, SoundEvents.BEACON_ACTIVATE, 0.5F, pitch * 0.92F);
  }

  public static void playOrderMissileImpact(Level level, Vec3 position, boolean highEntropy) {
    float pitch = highEntropy ? 0.8F : 1.0F;
    play(level, position, EIDSounds.ENTROPY_ORDER_MISSILE_IMPACT.get(), 1.2F, pitch);
    play(level, position, SoundEvents.GLASS_BREAK, 1.2F, pitch * 0.9F);
    play(level, position, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, pitch * 1.15F);
  }

  public static void playTimelineFreeze(Level level, Vec3 position, boolean highEntropy) {
    float pitch = highEntropy ? 0.74F : 0.92F;
    play(level, position, EIDSounds.TIMELINE_FREEZE.get(), 1.25F, pitch);
    play(level, position, SoundEvents.BEACON_ACTIVATE, 1.0F, pitch * 0.95F);
    play(level, position, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.85F, pitch * 1.35F);
  }

  public static void playTimelineShatter(Level level, Vec3 position, float pitch) {
    play(level, position, EIDSounds.TIMELINE_SHATTER.get(), 0.9F, pitch);
    play(level, position, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.72F, pitch * 1.1F);
    play(level, position, SoundEvents.AMETHYST_CLUSTER_HIT, 0.5F, pitch * 1.28F);
  }

  public static void playRiftOpen(Level level, Vec3 position) {
    play(level, position, EIDSounds.RIFT_OPEN.get(), 0.72F, 0.94F);
  }

  public static void playRiftClose(Level level, Vec3 position) {
    play(level, position, EIDSounds.RIFT_CLOSE.get(), 0.62F, 1.08F);
  }

  public static void playAreaExpand(Level level, Vec3 position, boolean increasingEntropy) {
    float pitch = increasingEntropy ? 0.8F : 0.94F;
    play(level, position, EIDSounds.ENTROPY_ICE_AREA_EXPAND.get(), 1.25F, pitch);
    play(level, position, SoundEvents.CONDUIT_ACTIVATE, 1.05F, pitch * 0.88F);
    play(level, position, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.85F, pitch * 1.28F);
  }

  /** A compact vanilla mix for local time contraction followed by an entropy-ice fracture. */
  public static void playReductionStrikeImpact(
      Level level, Vec3 position, EntropyBand entropyBand) {
    float pitch =
        switch (entropyBand) {
          case LOW -> 1.08F;
          case NORMAL -> 0.94F;
          case HIGH -> 0.80F;
        };
    play(level, position, SoundEvents.CONDUIT_DEACTIVATE, 0.72F, pitch * 0.90F);
    play(level, position, SoundEvents.END_PORTAL_FRAME_FILL, 0.44F, pitch * 0.78F);
    play(level, position, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.78F, pitch * 1.10F);
    play(level, position, SoundEvents.GLASS_BREAK, 0.34F, pitch * 1.26F);
  }

  public static void playCrystalForm(Level level, Vec3 position, boolean chaos) {
    if (chaos) {
      play(level, position, EIDSounds.ENTROPY_CRYSTAL_FORM.get(), 0.95F, 0.68F);
      play(level, position, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.34F, 0.65F);
      play(level, position, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.62F, 0.72F);
    } else {
      play(level, position, EIDSounds.ENTROPY_CRYSTAL_FORM.get(), 0.9F, 1.35F);
      play(level, position, SoundEvents.AMETHYST_BLOCK_CHIME, 0.82F, 1.55F);
      play(level, position, SoundEvents.AMETHYST_CLUSTER_PLACE, 0.6F, 1.38F);
    }
  }

  public static void playAvatarShell(Level level, Vec3 position, boolean highEntropy) {
    float pitch = highEntropy ? 0.78F : 1.0F;
    play(level, position, EIDSounds.ENTROPY_ICE_AVATAR_SHELL.get(), 1.25F, pitch);
    play(level, position, SoundEvents.BEACON_ACTIVATE, 1.0F, pitch * 0.95F);
    play(level, position, SoundEvents.AMETHYST_CLUSTER_PLACE, 1.0F, pitch * 1.25F);
  }

  public static void playReverseScaleRecord(Level level, Vec3 position) {
    play(level, position, EIDSounds.ENTROPY_REVERSE_SCALE_RECORD.get(), 0.62F, 1.05F);
    play(level, position, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.28F, 0.86F);
    play(level, position, SoundEvents.END_PORTAL_FRAME_FILL, 0.2F, 1.28F);
  }

  public static void playReverseScaleRestore(Level level, Vec3 position) {
    play(level, position, EIDSounds.ENTROPY_REVERSE_SCALE_RESTORE.get(), 0.58F, 1.12F);
    play(level, position, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.26F, 0.68F);
    play(level, position, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.34F, 0.9F);
  }

  public static void playChaosBreathStart(Level level, Vec3 position) {
    play(level, position, EIDSounds.ENTROPY_CHAOS_BREATH_START.get(), 0.62F, 0.9F);
    play(level, position, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.3F, 0.78F);
  }

  public static void playChaosBreathAmbient(Level level, Vec3 position) {
    play(level, position, SoundEvents.RESPAWN_ANCHOR_AMBIENT, 0.6F, 0.62F);
    play(level, position, SoundEvents.BREEZE_WHIRL, 0.54F, 0.68F);
    play(level, position, SoundEvents.PORTAL_AMBIENT, 0.38F, 0.6F);
    play(level, position, SoundEvents.CONDUIT_AMBIENT_SHORT, 0.34F, 0.74F);
    play(level, position, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.28F, 0.56F);
  }

  public static void playExileBreathStart(Level level, Vec3 position) {
    play(level, position, EIDSounds.ENTROPY_EXILE_BREATH_START.get(), 0.52F, 1.08F);
    play(level, position, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.24F, 1.18F);
  }

  public static void playExileBreathAmbient(Level level, Vec3 position) {
    play(level, position, SoundEvents.CONDUIT_AMBIENT_SHORT, 0.64F, 0.88F);
    play(level, position, SoundEvents.BREEZE_WHIRL, 0.5F, 0.84F);
    play(level, position, SoundEvents.BEACON_AMBIENT, 0.38F, 0.98F);
    play(level, position, SoundEvents.PORTAL_AMBIENT, 0.3F, 0.9F);
    play(level, position, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.26F, 1.08F);
  }

  public static void playStormStart(Level level, Vec3 position, boolean chaos) {
    float pitch = chaos ? 0.78F : 1.02F;
    play(level, position, EIDSounds.ENTROPY_ICE_STORM_START.get(), 0.72F, pitch);
    play(level, position, SoundEvents.AMETHYST_CLUSTER_PLACE, 0.45F, pitch * 1.16F);
  }

  public static void playStormAmbient(Level level, Vec3 position, boolean chaos) {
    float pitch = chaos ? 0.72F : 0.94F;
    play(level, position, SoundEvents.CONDUIT_AMBIENT, 0.56F, pitch);
    play(level, position, SoundEvents.BREEZE_WHIRL, 0.64F, pitch * 0.9F);
    play(level, position, SoundEvents.PORTAL_AMBIENT, 0.4F, pitch * 0.82F);
    play(level, position, SoundEvents.BEACON_AMBIENT, 0.34F, pitch * 0.98F);
    play(level, position, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.36F, pitch * 1.12F);
  }

  public static void playEntropyStateShift(Level level, Vec3 position, boolean increasing) {
    float pitch = increasing ? 0.82F : 1.16F;
    play(level, position, EIDSounds.ENTROPY_STATE_SHIFT.get(), 0.42F, pitch);
    play(level, position, SoundEvents.AMETHYST_BLOCK_CHIME, 0.24F, pitch * 1.1F);
  }

  public static void playTenacityImpact(Level level, Vec3 position, int tier) {
    if (tier <= 1) {
      play(level, position, SoundEvents.SHIELD_BLOCK, 0.62F, 1.72F);
      play(level, position, SoundEvents.AMETHYST_CLUSTER_HIT, 0.95F, 1.85F);
      play(level, position, SoundEvents.AMETHYST_BLOCK_CHIME, 0.58F, 1.72F);
    } else if (tier == 2) {
      play(level, position, SoundEvents.ANVIL_LAND, 0.28F, 0.66F);
      play(level, position, SoundEvents.NETHERITE_BLOCK_HIT, 0.72F, 0.62F);
      play(level, position, SoundEvents.BASALT_HIT, 0.58F, 0.72F);
    } else {
      play(level, position, SoundEvents.GLASS_BREAK, 1.25F, 0.82F);
      play(level, position, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.15F, 0.76F);
      play(level, position, SoundEvents.DEEPSLATE_TILES_BREAK, 0.55F, 0.68F);
    }
  }

  private static void play(
      Level level, Vec3 position, SoundEvent sound, float volume, float pitch) {
    level.playSound(
        null, position.x, position.y, position.z, sound, SoundSource.PLAYERS, volume, pitch);
  }
}
