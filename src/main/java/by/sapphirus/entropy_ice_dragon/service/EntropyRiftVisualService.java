package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

/** Short, purely visual rift afterimages. No entity or world is retained by the scheduler. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyRiftVisualService {
  private static final int LIFETIME_TICKS = 18;
  private static final Map<UUID, RiftVisual> ACTIVE = new HashMap<>();

  private EntropyRiftVisualService() {}

  public static void start(ServerPlayer player, Vec3 origin, Vec3 destination, double scale) {
    Vec3 forward = player.getLookAngle().normalize();
    Vec3 right = new Vec3(0.0, 1.0, 0.0).cross(forward);
    if (right.lengthSqr() < 1.0E-6) {
      right = new Vec3(1.0, 0.0, 0.0);
    }
    right = right.normalize();
    Vec3 up = forward.cross(right).normalize();
    RiftVisual visual =
        new RiftVisual(
            player.level().dimension(),
            player.level().getGameTime(),
            origin,
            destination,
            right,
            up,
            scale,
            Math.clamp(DragonVisualScale.particleCount(player, 12), 8, 24));
    ACTIVE.put(player.getUUID(), visual);
    emit(player.serverLevel(), visual, 0);
  }

  @SubscribeEvent
  public static void onTick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) {
      return;
    }
    RiftVisual visual = ACTIVE.get(player.getUUID());
    if (visual == null) {
      return;
    }
    long age = player.level().getGameTime() - visual.startedAt();
    if (age < 0
        || age >= LIFETIME_TICKS
        || !player.isAlive()
        || player.isRemoved()
        || !player.level().dimension().equals(visual.dimension())
        || ExileService.isExiled(player)
        || !PlayerUtil.playerIsEntropyIceDragon(player)) {
      ACTIVE.remove(player.getUUID());
      return;
    }
    if (age > 0 && age % 2 == 0) {
      emit(player.serverLevel(), visual, (int) age);
    }
  }

  private static void emit(ServerLevel level, RiftVisual visual, int age) {
    double collapse = 1.0 - smooth(age / (double) LIFETIME_TICKS);
    double expansion = 0.15 + 0.85 * smooth(age / 8.0);
    double close = smooth((LIFETIME_TICKS - age) / 6.0);
    emitRing(level, visual, visual.origin(), 1.15 * visual.scale() * collapse, age, true);
    emitRing(
        level, visual, visual.destination(), 1.4 * visual.scale() * expansion * close, age, false);
  }

  private static void emitRing(
      ServerLevel level,
      RiftVisual visual,
      Vec3 center,
      double radius,
      int age,
      boolean collapsing) {
    DustParticleOptions dust =
        new DustParticleOptions(
            collapsing ? new Vector3f(0.12F, 0.28F, 0.68F) : new Vector3f(0.58F, 0.88F, 1.0F),
            (float) (0.45 + 0.55 * smooth((LIFETIME_TICKS - age) / 6.0)));
    for (int index = 0; index < visual.points(); index++) {
      double angle = Math.PI * 2.0 * index / visual.points() + age * (collapsing ? -0.11 : 0.11);
      Vec3 radial = visual.right().scale(Math.cos(angle)).add(visual.up().scale(Math.sin(angle)));
      Vec3 position = center.add(radial.scale(radius));
      Vec3 motion = radial.scale(collapsing || age > 12 ? -0.065 : 0.035);
      level.sendParticles(
          dust, position.x, position.y, position.z, 0, motion.x, motion.y, motion.z, 1.0);
      if (index % 4 == 0) {
        level.sendParticles(
            collapsing ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.SNOWFLAKE,
            position.x,
            position.y,
            position.z,
            0,
            motion.x,
            motion.y,
            motion.z,
            1.0);
      }
    }
  }

  private static double smooth(double progress) {
    double clamped = Math.clamp(progress, 0.0, 1.0);
    return clamped * clamped * (3.0 - 2.0 * clamped);
  }

  @SubscribeEvent
  public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      ACTIVE.remove(player.getUUID());
    }
  }

  @SubscribeEvent
  public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      ACTIVE.remove(player.getUUID());
    }
  }

  @SubscribeEvent
  public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      ACTIVE.remove(player.getUUID());
    }
  }

  @SubscribeEvent
  public static void onClone(PlayerEvent.Clone event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      ACTIVE.remove(event.getOriginal().getUUID());
      ACTIVE.remove(player.getUUID());
    }
  }

  @SubscribeEvent
  public static void onDeath(LivingDeathEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      ACTIVE.remove(player.getUUID());
    }
  }

  @SubscribeEvent
  public static void onStop(ServerStoppedEvent event) {
    ACTIVE.clear();
  }

  private record RiftVisual(
      ResourceKey<Level> dimension,
      long startedAt,
      Vec3 origin,
      Vec3 destination,
      Vec3 right,
      Vec3 up,
      double scale,
      int points) {}
}
