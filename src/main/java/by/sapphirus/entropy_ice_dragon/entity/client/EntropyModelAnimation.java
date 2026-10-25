package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Small shared math for independent rigid parts; no simulation or gameplay state. */
final class EntropyModelAnimation {
  private EntropyModelAnimation() {}

  static double smooth(double t) {
    t = Math.clamp(t, 0.0, 1.0);
    return t * t * t * (10 + t * (-15 + 6 * t));
  }

  static double spring(double t) {
    t = Math.max(0, t);
    return 1 - Math.exp(-6 * t) * (Math.cos(9 * t) + 2.0 / 3.0 * Math.sin(9 * t));
  }

  static boolean visible(Player player, Minecraft minecraft) {
    return minecraft.player != null
        && player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && !player.isInvisibleTo(minecraft.player)
        && !player.hasEffect(EIDEffects.EXILE_EFFECT)
        && player.distanceToSqr(minecraft.player) <= 64 * 64
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  static void face(PoseStack poses, Vec3 forward) {
    poses.mulPose(Axis.YP.rotation((float) Math.atan2(forward.x, forward.z)));
    poses.mulPose(Axis.XP.rotation((float) -Math.asin(Math.clamp(forward.y, -1, 1))));
  }
}
