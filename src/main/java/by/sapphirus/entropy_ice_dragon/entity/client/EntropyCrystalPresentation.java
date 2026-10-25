package by.sapphirus.entropy_ice_dragon.entity.client;

import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.compat.EntropyCastingSupport;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Frame coordinates and an observed cast envelope; never decides whether a spell succeeded. */
final class EntropyCrystalPresentation {
  private EntropyCrystalPresentation() {}

  static Vec3 position(Player player, float partial) {
    return new Vec3(
        Mth.lerp(partial, player.xOld, player.getX()),
        Mth.lerp(partial, player.yOld, player.getY()),
        Mth.lerp(partial, player.zOld, player.getZ()));
  }

  static Vec3 forward(Player player, float partial) {
    return Vec3.directionFromRotation(0, player.getViewYRot(partial));
  }

  static Vec3 chest(Player player, float partial) {
    return position(player, partial).add(0, player.getBbHeight() * 0.53, 0);
  }

  static boolean visible(Player player, Minecraft minecraft) {
    return EntropyModelAnimation.visible(player, minecraft)
        && !(player == minecraft.player && minecraft.options.getCameraType().isFirstPerson());
  }

  static void at(PoseStack poses, Vec3 point, Vec3 camera) {
    Vec3 relative = point.subtract(camera);
    poses.translate(relative.x, relative.y, relative.z);
  }

  static double smooth(double t) {
    return EntropyModelAnimation.smooth(t);
  }

  static final class Charge {
    private DragonAbilityInstance ability;
    private int tick = -1;
    double progress;
    double lastSeen = -1000;
    double successAt = -1000;
    boolean confirmed;
    private long remoteEpoch = -1;
    private double snapshotAt = -1000;
    private double snapshotElapsed;
    private double snapshotCorrection;
    private int snapshotDuration = 60;
    private boolean remoteCharging;

    void observe(Player player, ResourceLocation id, float partial, double now) {
      if (player != Minecraft.getInstance().player) {
        if (remoteCharging) {
          // Extrapolate only between nearby snapshots, then hold and gently retire if updates stop.
          progress = Math.max(progress, Math.clamp(remoteElapsed(now) / snapshotDuration, 0, 1));
          lastSeen = Math.min(now, snapshotAt + 7);
        }
        return;
      }
      DragonAbilityInstance current = MagicData.getData(player).getCurrentlyCasting();
      if (current == null
          || !id.equals(current.location())
          || current.getCurrentTick() < 0
          || current.getCurrentTick() >= 60) {
        return;
      }
      int currentTick = current.getCurrentTick();
      // A new cast supersedes its predecessor's tail even inside the eight-tick release.
      // Keep the previous identity/tick while idle so a rewind remains detectable.
      if (ability != current || currentTick < tick) {
        confirmed = false;
        progress = 0;
      }
      ability = current;
      tick = currentTick;
      if (confirmed) {
        return;
      }
      var state = EntropyCastingSupport.state(current);
      int duration = Math.max(1, state.entropyIceDragon$displayCastTime(60));
      int elapsed = state.entropyIceDragon$displayCurrentTick(currentTick);
      progress = Math.clamp((elapsed + partial) / duration, 0, 1);
      lastSeen = now;
    }

    void snapshot(long epoch, int elapsed, int duration, double now) {
      if (epoch < remoteEpoch || (epoch == remoteEpoch && confirmed)) {
        return;
      }
      boolean newCast = epoch != remoteEpoch;
      double displayed = newCast ? elapsed : remoteElapsed(now);
      if (newCast) {
        confirmed = false;
        remoteEpoch = epoch;
        progress = 0;
      }
      snapshotAt = now;
      snapshotElapsed = displayed;
      snapshotCorrection = elapsed - displayed;
      snapshotDuration = Math.max(1, duration);
      remoteCharging = true;
      lastSeen = now;
    }

    private double remoteElapsed(double now) {
      double age = Math.clamp(now - snapshotAt, 0, 5);
      return snapshotElapsed + age + snapshotCorrection * smooth(age / 5);
    }

    void cancel(long epoch, double now) {
      if (epoch == remoteEpoch && !confirmed) {
        remoteCharging = false;
        lastSeen = now;
      }
    }

    void succeed(double now, long epoch) {
      if (now - lastSeen > 8) {
        progress = 1;
      }
      if (epoch >= 0) {
        remoteEpoch = epoch;
      }
      remoteCharging = false;
      confirmed = true;
      successAt = now;
      lastSeen = now;
    }

    double visibility(double now) {
      return confirmed ? 1 - smooth((now - successAt) / 8) : 1 - smooth((now - lastSeen) / 6);
    }

    double completion(double now) {
      return confirmed ? smooth((now - successAt) / 5) : 0;
    }

    boolean stale(double now) {
      return now - lastSeen > 80;
    }
  }
}
