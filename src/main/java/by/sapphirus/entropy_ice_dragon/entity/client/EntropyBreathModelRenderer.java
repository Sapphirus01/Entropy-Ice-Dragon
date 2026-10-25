package by.sapphirus.entropy_ice_dragon.entity.client;

import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import by.sapphirus.entropy_ice_dragon.service.EntropyVisualStateService;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Open-centred, model-only breath apparatus. Gameplay aim and damage remain server-owned. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyBreathModelRenderer {
  private static final ResourceLocation CHAOS =
      Entropy_ice_dragon.dragonSurvivalId("entropy_chaos_breath");
  private static final ResourceLocation EXILE =
      Entropy_ice_dragon.dragonSurvivalId("entropy_exile_breath");
  private static final Map<UUID, Breath> CHAOS_VIEWS = new HashMap<>();
  private static final Map<UUID, Breath> EXILE_VIEWS = new HashMap<>();
  private static final double HEARTBEAT_GRACE = 2.0;
  private static ClientLevel visualLevel;

  private EntropyBreathModelRenderer() {}

  /** Called only for an actual server damage/processing pulse, never from a render timer. */
  public static void onChaosPulse(Player player) {
    enterWorld(Minecraft.getInstance().level);
    if (visualLevel == null || player.level() != visualLevel) {
      return;
    }
    Breath view = CHAOS_VIEWS.computeIfAbsent(player.getUUID(), id -> new Breath(now(0)));
    view.pulseAt = now(0);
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
    float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
    double time = now(partial);
    for (Player player : visualLevel.players()) {
      if (!visible(player, minecraft)) {
        CHAOS_VIEWS.remove(player.getUUID());
        EXILE_VIEWS.remove(player.getUUID());
        continue;
      }
      DragonAbilityInstance casting = MagicData.getData(player).getCurrentlyCasting();
      draw(
          player,
          casting,
          false,
          CHAOS_VIEWS,
          time,
          partial,
          event,
          minecraft,
          player.hasEffect(EIDEffects.ENTROPY_TIME_EFFECT)
              || EntropyVisualStateService.isChaosBreathActive(player));
      draw(
          player,
          casting,
          true,
          EXILE_VIEWS,
          time,
          partial,
          event,
          minecraft,
          player.hasEffect(EIDEffects.ENTROPY_EXILE_BREATH_CONTROL_EFFECT));
    }
    // The owning level renderer flushes shared buffers in its normal stage order.
  }

  private static void draw(
      Player player,
      DragonAbilityInstance casting,
      boolean exile,
      Map<UUID, Breath> views,
      double time,
      float partial,
      RenderLevelStageEvent event,
      Minecraft minecraft,
      boolean channeling) {
    int castTicks = exile ? 30 : 2;
    boolean charging =
        casting != null
            && (exile ? EXILE : CHAOS).equals(casting.location())
            && casting.getCurrentTick() >= 0
            && casting.getCurrentTick() < castTicks;
    Breath view = views.get(player.getUUID());
    if (view == null) {
      if (!charging && !channeling) {
        return;
      }
      view = new Breath(time - (charging ? casting.getCurrentTick() + partial : 0));
      views.put(player.getUUID(), view);
    }
    double dt = Math.clamp(time - view.lastFrame, 0.0, 2.0);
    view.lastFrame = time;
    if (charging || channeling) {
      // Re-entry reverses the retiring envelope instead of creating a second apparatus.
      view.lastSignal = time;
      view.retirement = Math.max(0.0, view.retirement - dt * 1.6);
      double targetAge =
          charging
              ? Math.max(0, casting.getCurrentTick() + partial)
              : Math.max(exile ? 30 : 0, time - view.started);
      // A rapid restart resumes the visible pose instead of snapping an open crown to age zero.
      view.age = Math.max(view.age, targetAge);
      view.lastAge = view.age;
    } else {
      if (time - view.lastSignal > HEARTBEAT_GRACE) {
        view.retirement += dt;
      }
      view.age = view.lastAge;
    }
    double duration = exile ? 11.0 : 7.0;
    if (view.retirement >= duration) {
      views.remove(player.getUUID());
      return;
    }
    boolean firstPerson =
        player == minecraft.player && minecraft.options.getCameraType().isFirstPerson();
    float scale =
        firstPerson
            ? 0.85F
            : DragonVisualScale.modelRelativeTo(player, DragonVisualScale.SCALE_AT_GROWTH_50);
    Vec3 forward = player.getViewVector(partial).normalize();
    Vec3 mouth = EntropyOrderMissileChargeRenderer.mouth(player, partial, forward);
    Vec3 point = mouth.subtract(event.getCamera().getPosition());
    PoseStack poses = event.getPoseStack();
    poses.pushPose();
    try {
      poses.translate(point.x, point.y, point.z);
      // Heading is immediate. Only the independent parts ease; the spell never trails the aim.
      poses.mulPose(Axis.YP.rotation((float) Math.atan2(forward.x, forward.z)));
      poses.mulPose(Axis.XP.rotation((float) -Math.asin(forward.y)));
      poses.scale(scale, scale, scale);
      MultiBufferSource buffers = minecraft.renderBuffers().bufferSource();
      int light = minecraft.getEntityRenderDispatcher().getPackedLightCoords(player, partial);
      if (exile) {
        drawExile(view, time, poses, buffers, light);
      } else {
        // The public meal view includes a locked breath phase; don't read raw entropy alone.
        double entropy =
            EntropyFoodService.breathEntropy(player, EntropyAttachmentHandler.getEntropy(player));
        double target = Math.clamp(entropy / 20.0, 0.0, 1.0);
        view.entropyTone += (target - view.entropyTone) * (1.0 - Math.exp(-dt / 5.0));
        drawChaos(view, time, poses, buffers, light);
      }
    } finally {
      poses.popPose();
    }
  }

  private static void drawChaos(
      Breath view, double time, PoseStack poses, MultiBufferSource buffers, int light) {
    double born = smooth(view.age / 6.0);
    double retire = smooth(view.retirement / 7.0);
    double visibility = born * (1.0 - retire);
    // One damped overshoot as the two trios open, followed by a quiet alternating pressure motion.
    double pulseAge = time - view.pulseAt;
    double pressure =
        pulseAge >= 0 && pulseAge < 9
            ? Math.sin(pulseAge * Math.PI / 9.0) * Math.exp(-pulseAge / 5.0)
            : 0;
    for (int index = 0; index < 6; index++) {
      int row = index / 3;
      double phase = index % 3 * Math.PI * 2.0 / 3.0 + row * Math.PI / 3.0;
      double deploy = spring(Math.max(0.0, view.age - row * 1.1) / 6.0);
      double settle = Math.sin(time * 0.20 + row * Math.PI) * 0.012 * born;
      double radius = 0.32 + 0.20 * deploy + row * 0.07 + settle;
      // Close toward the mouth but keep the axial opening clear until the model is tiny.
      radius *= 1.0 - retire * 0.22;
      double z = 0.08 + row * 0.29 + deploy * 0.12 - pressure * 0.09;
      z -= retire * 0.22;
      poses.pushPose();
      try {
        poses.translate(Math.sin(phase) * radius, Math.cos(phase) * radius, z);
        poses.mulPose(Axis.ZP.rotation((float) -phase));
        // Start edge-on. The long axis tips slightly forward while the broad blue face unfolds.
        poses.mulPose(Axis.XP.rotationDegrees((float) (22 - 10 * deploy + pressure * 8)));
        poses.mulPose(Axis.YP.rotationDegrees((float) (84 * (1 - deploy) + retire * 86)));
        float size = (float) ((0.64 + view.entropyTone * 0.06) * visibility);
        poses.scale(size, size, size);
        if (size > 0.002F) {
          EntropySkillModels.render(EntropySkillModels.Part.CHAOS_VANE, poses, buffers, light);
        }
      } finally {
        poses.popPose();
      }
    }
  }

  private static void drawExile(
      Breath view, double time, PoseStack poses, MultiBufferSource buffers, int light) {
    double appearance = smooth(view.age / 5.0);
    for (int frame = 0; frame < 3; frame++) {
      double align = smooth((view.age - frame * 4.0) / 14.0);
      double separate = spring(Math.max(0, view.age - 11.0 - frame * 2.0) / 15.0);
      double fold = smooth((view.retirement - (2 - frame) * 1.3) / 7.0);
      double disappear = smooth((view.retirement - 4.0) / 7.0);
      double visibility = appearance * (1 - disappear);
      double channel = smooth((view.age - 28.0) / 6.0) * (1 - fold);
      // A single slow pressure wave travels from near to far; it is not a damage pulse.
      double wave = Math.sin(time * 0.22 - frame * 0.9) * 0.016 * channel;
      double radius = (0.35 + frame * 0.15) * (0.68 + 0.32 * separate);
      radius = radius * (1 - fold * 0.15) + wave;
      double z = 0.08 + (0.20 + frame * 0.40) * separate * (1 - fold);
      double angle = (frame - 1) * 27.0 * (1 - align) + fold * (frame - 1) * 12;
      for (int corner = 0; corner < 4; corner++) {
        poses.pushPose();
        try {
          poses.translate(0, 0, z);
          poses.mulPose(Axis.ZP.rotationDegrees((float) angle));
          poses.mulPose(Axis.YP.rotationDegrees((float) (1 - align) * (frame - 1) * 13));
          poses.mulPose(Axis.ZP.rotationDegrees(-corner * 90));
          poses.translate(0, radius, 0);
          poses.mulPose(Axis.XP.rotationDegrees((float) (fold * 82)));
          // Each V covers part of two diamond edges; the midpoint gaps remain open.
          float size = (float) (radius * 1.04 * visibility);
          poses.scale(size, size, size);
          if (size > 0.002F) {
            EntropySkillModels.render(EntropySkillModels.Part.EXILE_CORNER, poses, buffers, light);
          }
        } finally {
          poses.popPose();
        }
      }
    }
  }

  @SubscribeEvent
  public static void onTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    enterWorld(minecraft.level);
    if (visualLevel == null || minecraft.isPaused()) {
      return;
    }
    CHAOS_VIEWS.entrySet().removeIf(entry -> expired(entry, minecraft));
    EXILE_VIEWS.entrySet().removeIf(entry -> expired(entry, minecraft));
  }

  private static boolean expired(Map.Entry<UUID, Breath> entry, Minecraft minecraft) {
    Player player = visualLevel.getPlayerByUUID(entry.getKey());
    return player == null
        || !visible(player, minecraft)
        || now(0) - entry.getValue().lastSignal > 25;
  }

  private static boolean visible(Player player, Minecraft minecraft) {
    return minecraft.player != null
        && player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && !player.isInvisibleTo(minecraft.player)
        && !player.hasEffect(EIDEffects.EXILE_EFFECT)
        && player.distanceToSqr(minecraft.player) <= 64 * 64
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  private static double now(float partial) {
    return visualLevel == null ? 0 : visualLevel.getGameTime() + partial;
  }

  private static void enterWorld(ClientLevel level) {
    if (visualLevel != level) {
      CHAOS_VIEWS.clear();
      EXILE_VIEWS.clear();
      visualLevel = level;
    }
  }

  private static double smooth(double t) {
    t = Math.clamp(t, 0, 1);
    return t * t * t * (10 + t * (-15 + 6 * t));
  }

  private static double spring(double t) {
    return EntropyModelAnimation.spring(t);
  }

  private static final class Breath {
    private final double started;
    private double lastSignal;
    private double lastFrame;
    private double lastAge;
    private double age;
    private double retirement;
    private double pulseAt = -1000;
    private double entropyTone;

    private Breath(double started) {
      this.started = started;
      lastSignal = started;
      lastFrame = started;
    }
  }
}
