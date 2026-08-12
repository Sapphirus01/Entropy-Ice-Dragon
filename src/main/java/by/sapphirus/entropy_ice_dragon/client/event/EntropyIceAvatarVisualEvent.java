package by.sapphirus.entropy_ice_dragon.client.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAvatarService;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.joml.Vector3f;

/** Client-only avatar overlay and bounded particle-shell projection. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyIceAvatarVisualEvent {
  private static final int PARTICLE_INTERVAL_TICKS = 4;
  private static final int SHELL_PARTICLE_COUNT = 5;
  private static final int LOW_OVERLAY_COLOR = 0x243D8DFF;
  private static final int HIGH_OVERLAY_COLOR = 0x286550C8;
  private static final Set<Integer> VISIBLE_AVATARS = new HashSet<>();
  private static final DustParticleOptions LOW_DUST =
      new DustParticleOptions(new Vector3f(0.38F, 0.78F, 1.0F), 0.55F);
  private static final DustParticleOptions HIGH_DUST =
      new DustParticleOptions(new Vector3f(0.42F, 0.28F, 0.92F), 0.55F);

  private EntropyIceAvatarVisualEvent() {}

  /** Drawn before the HUD so health, chat, menus, and debug text remain unobscured above it. */
  @SubscribeEvent
  public static void onRenderGui(RenderGuiEvent.Pre event) {
    Minecraft minecraft = Minecraft.getInstance();
    Player player = minecraft.player;
    if (!isVisibleAvatar(player, player)) {
      return;
    }

    boolean highEntropy = EntropyIceAvatarService.isHighEntropyVisual(player);
    event
        .getGuiGraphics()
        .fill(
            0,
            0,
            event.getGuiGraphics().guiWidth(),
            event.getGuiGraphics().guiHeight(),
            highEntropy ? HIGH_OVERLAY_COLOR : LOW_OVERLAY_COLOR);
  }

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    ClientLevel level = minecraft.level;
    Player observer = minecraft.player;
    if (level == null || observer == null) {
      VISIBLE_AVATARS.clear();
      return;
    }

    Set<Integer> visibleNow = new HashSet<>();
    for (Player avatar : level.players()) {
      if (!isVisibleAvatar(avatar, observer)) {
        continue;
      }
      visibleNow.add(avatar.getId());
      boolean highEntropy = EntropyIceAvatarService.isHighEntropyVisual(avatar);
      if (VISIBLE_AVATARS.add(avatar.getId())) {
        spawnActivationBurst(level, avatar, highEntropy);
      }
      if (avatar.tickCount % PARTICLE_INTERVAL_TICKS == 0) {
        spawnParticleShell(level, avatar, highEntropy);
      }
    }
    VISIBLE_AVATARS.retainAll(visibleNow);
  }

  private static void spawnParticleShell(ClientLevel level, Player avatar, boolean highEntropy) {
    DustParticleOptions dust = highEntropy ? HIGH_DUST : LOW_DUST;
    ParticleOptions accent = highEntropy ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.SNOWFLAKE;
    double radius = Math.max(0.35, avatar.getBbWidth() * 0.62);
    double basePhase = avatar.tickCount * 0.11;

    for (int index = 0; index < SHELL_PARTICLE_COUNT; index++) {
      double angle = basePhase + index * Math.PI * 2.0 / SHELL_PARTICLE_COUNT;
      double heightFraction = 0.18 + index * 0.68 / (SHELL_PARTICLE_COUNT - 1);
      double x = avatar.getX() + Math.cos(angle) * radius;
      double y = avatar.getY() + avatar.getBbHeight() * heightFraction;
      double z = avatar.getZ() + Math.sin(angle) * radius;
      level.addParticle(dust, x, y, z, 0.0, 0.008, 0.0);
    }

    double accentAngle = basePhase + Math.PI * 0.5;
    level.addParticle(
        accent,
        avatar.getX() + Math.cos(accentAngle) * radius * 0.8,
        avatar.getY() + avatar.getBbHeight() * 0.55,
        avatar.getZ() + Math.sin(accentAngle) * radius * 0.8,
        0.0,
        0.01,
        0.0);
  }

  private static void spawnActivationBurst(ClientLevel level, Player avatar, boolean highEntropy) {
    DustParticleOptions dust = highEntropy ? HIGH_DUST : LOW_DUST;
    double radius = Math.max(0.45, avatar.getBbWidth() * 0.78);
    for (int index = 0; index < 18; index++) {
      double angle = index * Math.PI * 2.0 / 18.0;
      double y = avatar.getY() + avatar.getBbHeight() * (0.18 + (index % 4) * 0.2);
      level.addParticle(
          dust,
          avatar.getX() + Math.cos(angle) * radius,
          y,
          avatar.getZ() + Math.sin(angle) * radius,
          Math.cos(angle) * 0.018,
          0.018,
          Math.sin(angle) * 0.018);
    }
  }

  private static boolean isVisibleAvatar(Player avatar, Player observer) {
    return avatar != null
        && observer != null
        && avatar.isAlive()
        && !avatar.isRemoved()
        && !avatar.isInvisibleTo(observer)
        && !avatar.hasEffect(EIDEffects.EXILE_EFFECT)
        && avatar.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
  }
}
