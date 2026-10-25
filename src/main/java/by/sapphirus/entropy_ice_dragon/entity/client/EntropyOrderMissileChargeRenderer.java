package by.sapphirus.entropy_ice_dragon.entity.client;

import by.dragonsurvivalteam.dragonsurvival.client.render.ClientDragonRenderer;
import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonRenderer;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyOrderMissileEntity;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Mouth charge and visual-only release blend; the server owns the projectile's collision path. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyOrderMissileChargeRenderer {
  private static final ResourceLocation ABILITY =
      Entropy_ice_dragon.dragonSurvivalId("entropy_order_missile");
  private static final int CAST_TICKS = 20;
  // Charge-only proportions: keep flight meshes and their existing release blend unchanged.
  private static final float CHARGE_MISSILE_SCALE = 0.70F;
  private static final float CHARGE_FRAGMENT_SCALE = 0.85F;
  private static final double CHARGE_ORBIT_SCALE = 1.20;
  private static final Map<UUID, Charge> CHARGES = new HashMap<>();
  private static final Map<UUID, Mouth> MOUTHS = new HashMap<>();
  private static final Map<UUID, Launch> LAUNCHES = new HashMap<>();
  private static ClientLevel visualLevel;

  private EntropyOrderMissileChargeRenderer() {}

  @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
  public static void onRenderedPlayer(RenderPlayerEvent.Pre event) {
    Minecraft minecraft = Minecraft.getInstance();
    enterWorld(minecraft.level);
    Player player = event.getEntity();
    if (!visible(player, minecraft)
        || (player == minecraft.player && minecraft.options.getCameraType().isFirstPerson())) {
      return;
    }
    var dragon = ClientDragonRenderer.getDragon(player);
    if (dragon == null || dragon.renderingWasCancelled) {
      return;
    }
    Map<String, Vec3> bones = DragonRenderer.BONE_POSITIONS.get(dragon.getId());
    Vec3 point = bones == null ? null : bones.get("BreathSource");
    double range = Math.max(3.0, player.getBbWidth() * 3.0 + player.getBbHeight());
    if (point != null
        && point.lengthSqr() > 1.0E-8
        && point.distanceToSqr(player.position()) < range * range) {
      // GeckoLib builds this point from the animated bone plus DragonEntity.position(), which
      // DS delegates to the player's current tick position. Keep only the animated offset:
      // using that raw world point beside an interpolated dragon/camera produces movement jitter.
      // DS has already removed its model offset; do not add that offset a second time.
      MOUTHS.put(
          player.getUUID(),
          new Mouth(point.subtract(player.position()), player.level().getGameTime()));
    }
  }

  @SubscribeEvent
  public static void onRenderLevel(RenderLevelStageEvent event) {
    if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
      return;
    }
    Minecraft minecraft = Minecraft.getInstance();
    enterWorld(minecraft.level);
    if (visualLevel == null || minecraft.player == null) {
      return;
    }
    float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
    double now = time(partialTick);
    for (Player player : visualLevel.players()) {
      if (!visible(player, minecraft)) {
        CHARGES.remove(player.getUUID());
        continue;
      }
      DragonAbilityInstance ability = MagicData.getData(player).getCurrentlyCasting();
      Charge charge = CHARGES.get(player.getUUID());
      boolean casting =
          ability != null
              && ABILITY.equals(ability.location())
              && ability.getCurrentTick() >= 0
              && ability.getCurrentTick() < CAST_TICKS;
      if (casting) {
        int tick = ability.getCurrentTick();
        if (charge == null || charge.ability != ability || tick < charge.tick) {
          charge = new Charge(ability);
          CHARGES.put(player.getUUID(), charge);
        }
        charge.tick = tick;
        if (charge.consumed) {
          continue;
        }
        charge.lastSeen = now;
        charge.forward = player.getViewVector(partialTick).normalize();
        charge.position = mouth(player, partialTick, charge.forward);
        charge.progress = Math.clamp((tick + partialTick) / CAST_TICKS, 0.0, 1.0);
      } else if (charge == null || charge.consumed || now - charge.lastSeen > 3.0) {
        continue;
      }
      // Cancellation contracts over three ticks; a tracked missile claims the charge immediately.
      double fade = casting ? 1.0 : 1.0 - smooth((now - charge.lastSeen) / 3.0);
      renderCharge(
          player, charge, fade, event.getCamera().getPosition(), event.getPoseStack(), minecraft);
    }
    // LevelRenderer performs the shared buffer flush and transparency ordering later in this stage.
  }

  private static void renderCharge(
      Player player,
      Charge charge,
      double fade,
      Vec3 camera,
      PoseStack poses,
      Minecraft minecraft) {
    if (charge.position == null || fade <= 0.0 || charge.progress <= 0.001) {
      return;
    }
    double progress = smooth(charge.progress);
    float modelScale =
        DragonVisualScale.modelRelativeTo(player, DragonVisualScale.SCALE_AT_GROWTH_50);
    MultiBufferSource buffers = minecraft.renderBuffers().bufferSource();
    Vec3 relative = charge.position.subtract(camera);
    poses.pushPose();
    try {
      poses.translate(relative.x, relative.y, relative.z);
      poses.mulPose(Axis.YP.rotation((float) Math.atan2(charge.forward.x, charge.forward.z)));
      poses.mulPose(Axis.XP.rotation((float) -Math.asin(charge.forward.y)));
      poses.mulPose(Axis.ZP.rotationDegrees((float) ((charge.progress - 1.0) * CAST_TICKS * 2.5)));
      float size = (float) (1.7 * CHARGE_MISSILE_SCALE * modelScale * progress * fade);
      poses.scale(size, size, size);
      EntropyProjectileModels.renderOrderCharge(
          minecraft.getItemRenderer(),
          minecraft.getModelManager(),
          false,
          poses,
          buffers,
          LightTexture.FULL_BRIGHT);
    } finally {
      poses.popPose();
    }
    Vec3 right = right(charge.forward);
    Vec3 up = charge.forward.cross(right).normalize();
    int count = Math.clamp(charge.ability.level(), 1, 4);
    double radius =
        (1.8 - 1.25 * progress)
            * CHARGE_ORBIT_SCALE
            * DragonVisualScale.orderMissileOrbitRelativeTo(player);
    for (int index = 0; index < count; index++) {
      double angle = (charge.progress - 1.0) * CAST_TICKS * 0.3 + index * Math.PI * 2.0 / count;
      Vec3 radial = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
      Vec3 point = relative.add(radial.scale(radius));
      Vec3 tangent = charge.forward.cross(radial).normalize();
      poses.pushPose();
      try {
        poses.translate(point.x, point.y, point.z);
        poses.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), tangent.toVector3f()));
        float size =
            (float)
                (1.05
                    * CHARGE_FRAGMENT_SCALE
                    * modelScale
                    * Math.min(1.0, charge.progress * 4.0)
                    * fade);
        poses.scale(size, size, size);
        EntropyProjectileModels.renderOrderCharge(
            minecraft.getItemRenderer(),
            minecraft.getModelManager(),
            true,
            poses,
            buffers,
            LightTexture.FULL_BRIGHT);
      } finally {
        poses.popPose();
      }
    }
  }

  public static Vec3 launchOffset(EntropyOrderMissileEntity projectile, float partialTick) {
    Launch launch = launch(projectile, partialTick);
    return launch == null ? Vec3.ZERO : launch.offset.scale(releaseWeight(launch, partialTick));
  }

  /** The fragments use the same center blend and gently open into their existing flight orbit. */
  public static Vec3 fragmentPosition(
      EntropyOrderMissileEntity projectile, Vec3 position, float partialTick) {
    Launch launch = launch(projectile, partialTick);
    if (launch == null) {
      return position;
    }
    double weight = releaseWeight(launch, partialTick);
    Vec3 radial = position.subtract(projectilePosition(projectile, partialTick));
    return position.add(launch.offset.scale(weight)).add(radial.scale((0.55 / 2.0 - 1.0) * weight));
  }

  private static Launch launch(EntropyOrderMissileEntity projectile, float partialTick) {
    enterWorld(Minecraft.getInstance().level);
    if (visualLevel == null
        || projectile == null
        || projectile.isRemoved()
        || projectile.isGrounded()) {
      return null;
    }
    Launch existing = LAUNCHES.get(projectile.getUUID());
    if (existing != null) {
      return existing;
    }
    if (!(projectile.getOwner() instanceof Player player) || projectile.tickCount > 4) {
      return null;
    }
    Charge charge = CHARGES.get(player.getUUID());
    double now = time(partialTick);
    if (charge == null
        || charge.consumed
        || charge.position == null
        || charge.progress < 0.65
        || now - charge.lastSeen > 5.0) {
      return null;
    }
    Vec3 offset = charge.position.subtract(projectilePosition(projectile, partialTick));
    // Packet delay may put a high-entropy missile several blocks ahead on its first client frame.
    // Claim the old charge even if a teleport makes visual blending inappropriate.
    charge.consumed = true;
    double limit =
        Math.max(6.0, player.getBbWidth() * 4.0) + projectile.getDeltaMovement().length() * 5.0;
    if (offset.lengthSqr() > limit * limit) {
      return null;
    }
    Launch result = new Launch(offset, now);
    LAUNCHES.put(projectile.getUUID(), result);
    return result;
  }

  private static double releaseWeight(Launch launch, float partialTick) {
    return 1.0 - smooth((time(partialTick) - launch.started) / 4.0);
  }

  private static Vec3 projectilePosition(EntropyOrderMissileEntity projectile, float partialTick) {
    // EntityRenderDispatcher and the orbital displays use xOld, not Entity#getPosition's xo.
    if (projectile.tickCount == 0) {
      return projectile.position();
    }
    return new Vec3(
        Mth.lerp(partialTick, projectile.xOld, projectile.getX()),
        Mth.lerp(partialTick, projectile.yOld, projectile.getY()),
        Mth.lerp(partialTick, projectile.zOld, projectile.getZ()));
  }

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    enterWorld(minecraft.level);
    if (visualLevel == null || minecraft.isPaused()) {
      return;
    }
    double now = time(0.0F);
    CHARGES.values().removeIf(charge -> now - charge.lastSeen > 10.0);
    LAUNCHES.values().removeIf(launch -> now - launch.started > 20.0);
    MOUTHS.values().removeIf(mouth -> visualLevel.getGameTime() - mouth.tick > 2);
  }

  public static Vec3 mouth(Player player, float partialTick, Vec3 forward) {
    Minecraft minecraft = Minecraft.getInstance();
    enterWorld(minecraft.level);
    boolean firstPerson =
        player == minecraft.player && minecraft.options.getCameraType().isFirstPerson();
    Mouth cached = MOUTHS.get(player.getUUID());
    long age = cached == null ? Long.MAX_VALUE : player.level().getGameTime() - cached.tick;
    if (!firstPerson && cached != null && age >= 0 && age <= 1) {
      return playerRenderPosition(player, partialTick).add(cached.offset);
    }
    double scale = Math.clamp(player.getScale(), 0.5F, 3.0F);
    Vec3 eye =
        firstPerson
            ? minecraft.gameRenderer.getMainCamera().getPosition()
            : playerRenderPosition(player, partialTick).add(0.0, player.getEyeHeight(), 0.0);
    return eye.add(forward.scale(0.8 * scale)).add(0.0, -0.12 * scale, 0.0);
  }

  private static Vec3 playerRenderPosition(Player player, float partialTick) {
    // Match LevelRenderer#renderEntity, not getPosition/getEyePosition (which interpolate xo).
    return new Vec3(
        Mth.lerp(partialTick, player.xOld, player.getX()),
        Mth.lerp(partialTick, player.yOld, player.getY()),
        Mth.lerp(partialTick, player.zOld, player.getZ()));
  }

  private static Vec3 right(Vec3 forward) {
    return forward
        .cross(Math.abs(forward.y) < 0.999 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0))
        .normalize();
  }

  private static boolean visible(Player player, Minecraft minecraft) {
    return minecraft.player != null
        && player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && !player.isInvisibleTo(minecraft.player)
        && player.distanceToSqr(minecraft.player) <= 64.0 * 64.0
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  private static double time(float partialTick) {
    return visualLevel == null ? 0.0 : visualLevel.getGameTime() + partialTick;
  }

  private static double smooth(double progress) {
    double t = Math.clamp(progress, 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
  }

  private static void enterWorld(ClientLevel level) {
    if (visualLevel != level) {
      CHARGES.clear();
      MOUTHS.clear();
      LAUNCHES.clear();
      visualLevel = level;
    }
  }

  private static final class Charge {
    private final DragonAbilityInstance ability;
    private int tick;
    private double lastSeen;
    private double progress;
    private Vec3 position;
    private Vec3 forward;
    private boolean consumed;

    private Charge(DragonAbilityInstance ability) {
      this.ability = ability;
    }
  }

  private record Mouth(Vec3 offset, long tick) {}

  private record Launch(Vec3 offset, double started) {}
}
