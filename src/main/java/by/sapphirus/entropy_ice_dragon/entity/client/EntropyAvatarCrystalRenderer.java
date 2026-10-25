package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Transient independent models only. The existing blur-shell event is deliberately untouched. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyAvatarCrystalRenderer {
  private static final ResourceLocation ABILITY =
      Entropy_ice_dragon.dragonSurvivalId("entropy_ice_avatar");

  /** Enlarges fragments and their imprint spacing together, preserving the diamond's open side. */
  private static final float FRAGMENT_SCALE = 1.30F;

  /** Encloses the selected fragment mesh around its authored (0.5, 0.5, 0.5) pivot. */
  private static final double FRAGMENT_RADIUS = .35;

  private static final Map<UUID, View> VIEWS = new HashMap<>();
  private static ClientLevel level;

  private EntropyAvatarCrystalRenderer() {}

  public static void accept(Player player, EntropyDefenseVisualPayload packet) {
    enterWorld();
    if (level == null
        || player.level() != level
        || !EntropyModelAnimation.visible(player, Minecraft.getInstance())) {
      return;
    }
    double now = level.getGameTime();
    View view = VIEWS.computeIfAbsent(player.getUUID(), key -> new View());
    view.lastEvent = now;
    switch (packet.kind()) {
      case AVATAR_START -> view.charge.succeed(now, packet.castEpoch());
      case AVATAR_CHARGE -> {
        if (player != Minecraft.getInstance().player) {
          view.charge.snapshot(
              packet.castEpoch(), packet.castElapsed(), packet.castDuration(), now);
        }
      }
      case AVATAR_CANCEL -> {
        if (player != Minecraft.getInstance().player) {
          view.charge.cancel(packet.castEpoch(), now);
        }
      }
      case AVATAR_STACK -> view.stackAt = now;
      case AVATAR_END -> {
        view.endAt = now;
        view.load = Math.clamp(packet.amount(), 0, 2);
        view.hits.clear();
      }
      case AVATAR_HIT -> {
        Vec3 direction =
            packet.direction().lengthSqr() < 1.0E-8
                ? player.getLookAngle().scale(-1)
                : packet.direction().normalize();
        for (Hit hit : view.hits) {
          if (now - hit.started < 2 && hit.direction.dot(direction) > 0.7) {
            hit.weight = Math.min(1, hit.weight + packet.amount());
            return;
          }
        }
        if (view.hits.size() >= 6) {
          view.hits.removeFirst();
        }
        view.hits.add(new Hit(now, direction, Math.clamp(packet.amount(), 0, 1)));
      }
      default -> {}
    }
  }

  @SubscribeEvent
  public static void render(RenderLevelStageEvent event) {
    if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
      return;
    }
    enterWorld();
    Minecraft minecraft = Minecraft.getInstance();
    if (level == null || minecraft.player == null) {
      return;
    }
    float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
    double now = level.getGameTime() + partial;
    for (Player player : level.players()) {
      if (!EntropyModelAnimation.visible(player, minecraft)) {
        VIEWS.remove(player.getUUID());
        continue;
      }
      View view = VIEWS.computeIfAbsent(player.getUUID(), key -> new View());
      view.charge.observe(player, ABILITY, partial, now);
      view.hits.removeIf(hit -> now - hit.started >= 8);
      boolean firstPerson =
          player == minecraft.player && minecraft.options.getCameraType().isFirstPerson();
      PoseStack poses = event.getPoseStack();
      MultiBufferSource buffers = minecraft.renderBuffers().bufferSource();
      Vec3 camera = event.getCamera().getPosition();
      float scale = DragonVisualScale.modelRelativeTo(player, DragonVisualScale.SCALE_AT_GROWTH_50);
      Vec3 forward = EntropyCrystalPresentation.forward(player, partial);
      Vec3 right = new Vec3(forward.z, 0, -forward.x);
      Vec3 chest = EntropyCrystalPresentation.chest(player, partial);
      Vec3 offset =
          forward.scale(player.getBbWidth() * .7).add(right.scale(player.getBbWidth() * .45));
      double visibility = view.charge.visibility(now);
      if (visibility > .001 && view.charge.progress > 0) {
        double finish = view.charge.completion(now);
        double progress = view.charge.progress + (1 - view.charge.progress) * finish;
        double squeeze = .06 * Math.sin(finish * Math.PI * 2) * Math.exp(-finish * 3);
        drawImprint(
            poses,
            buffers,
            camera,
            chest.add(offset.scale(1 - finish)),
            forward,
            scale,
            progress,
            visibility,
            0,
            squeeze,
            firstPerson);
      }
      double endAge = now - view.endAt;
      if (endAge >= 0 && endAge < 14) {
        double appear = EntropyCrystalPresentation.smooth(endAge / 2);
        double split = EntropyCrystalPresentation.smooth((endAge - 3) / 7);
        double fade = 1 - EntropyCrystalPresentation.smooth((endAge - 7) / 7);
        double squeeze = .06 * Math.sin(Math.min(1, endAge / 4) * Math.PI);
        drawImprint(
            poses,
            buffers,
            camera,
            chest.add(offset.scale(.55)),
            forward,
            scale,
            1,
            appear * fade,
            split * (1 + view.load * .15),
            squeeze,
            firstPerson);
      }
      double stackAge = now - view.stackAt;
      if (stackAge >= 0 && stackAge < 9) {
        poses.pushPose();
        try {
          double fade = 1 - EntropyCrystalPresentation.smooth(stackAge / 9);
          Vec3 point = chest.add(right.scale(player.getBbWidth() * .5 * fade));
          EntropyCrystalPresentation.at(poses, point, camera);
          EntropyModelAnimation.face(poses, forward);
          poses.mulPose(Axis.YP.rotationDegrees((float) (180 * stackAge / 9)));
          float size =
              (float)
                  (.32
                      * scale
                      * FRAGMENT_SCALE
                      * fade
                      * EntropyCrystalPresentation.smooth(stackAge / 2));
          size = cameraSafeScale(size, FRAGMENT_RADIUS, point, camera, firstPerson);
          if (size > 0) {
            poses.scale(size, size, size);
            EntropySkillModels.render(
                EntropySkillModels.Part.FRAGMENT, poses, buffers, LightTexture.FULL_BRIGHT);
          }
        } finally {
          poses.popPose();
        }
      }
      // Only the requested fragments opt into local first person; body cracks remain external.
      if (firstPerson) {
        continue;
      }
      for (Hit hit : view.hits) {
        double age = now - hit.started;
        double press = Math.sin(Math.min(1, age / 4) * Math.PI) * .11;
        double show =
            EntropyCrystalPresentation.smooth(age / 1.3)
                * (1 - EntropyCrystalPresentation.smooth((age - 3) / 5));
        Vec3 surface = chest.add(hit.direction.scale(player.getBbWidth() * (.66 - press)));
        poses.pushPose();
        try {
          EntropyCrystalPresentation.at(poses, surface, camera);
          EntropyModelAnimation.face(poses, hit.direction);
          poses.mulPose(
              Axis.ZP.rotationDegrees((float) (10 * Math.sin(age * .7) * Math.exp(-age / 2))));
          float size = (float) (scale * (.8 + .5 * hit.weight) * show);
          poses.scale(size, size, size * (float) (1 - press * 2));
          EntropySkillModels.render(
              EntropySkillModels.Part.AVATAR_CRACK, poses, buffers, LightTexture.FULL_BRIGHT);
        } finally {
          poses.popPose();
        }
      }
    }
  }

  private static void drawImprint(
      PoseStack poses,
      MultiBufferSource buffers,
      Vec3 camera,
      Vec3 point,
      Vec3 forward,
      float scale,
      double progress,
      double visibility,
      double split,
      double squeeze,
      boolean firstPerson) {
    double gather = EntropyCrystalPresentation.smooth((progress - .25) / .7);
    double lock = EntropyModelAnimation.spring(Math.max(0, progress - .78) / .22);
    double radius = .23 + .31 * (1 - gather) - .025 * lock + split * .28 - squeeze;
    float size = (float) (.50 * visibility * EntropyCrystalPresentation.smooth(progress * 5));
    double depth = .12 * (1 - gather);
    double bound = Math.sqrt(radius * radius + depth * depth) + size * FRAGMENT_RADIUS;
    float imprintScale = cameraSafeScale(scale * FRAGMENT_SCALE, bound, point, camera, firstPerson);
    if (imprintScale <= 0) {
      return;
    }
    poses.pushPose();
    try {
      EntropyCrystalPresentation.at(poses, point, camera);
      EntropyModelAnimation.face(poses, forward);
      poses.scale(imprintScale, imprintScale, imprintScale);
      for (int i = 0; i < 3; i++) {
        double angle = i * Math.PI / 2 + Math.PI / 4 + (1 - gather) * 2.4;
        poses.pushPose();
        try {
          poses.translate(
              Math.sin(angle) * radius, Math.cos(angle) * radius, (i - 1) * .12 * (1 - gather));
          // Tangential edges form three sides of a diamond, not three radial spokes.
          poses.mulPose(Axis.ZP.rotation((float) (Math.PI / 2 - angle + (1 - gather) * .65)));
          poses.mulPose(
              Axis.YP.rotationDegrees((float) (75 * (1 - gather) + split * (i - 1) * 75)));
          poses.scale(size, size, size);
          EntropySkillModels.render(
              EntropySkillModels.Part.FRAGMENT, poses, buffers, LightTexture.FULL_BRIGHT);
        } finally {
          poses.popPose();
        }
      }
    } finally {
      poses.popPose();
    }
  }

  private static float cameraSafeScale(
      float scale, double radius, Vec3 point, Vec3 camera, boolean firstPerson) {
    if (!firstPerson) {
      return scale;
    }
    // Shrink the world-attached composition near the eye instead of relocating it onto the view.
    double clearance = Math.max(0, point.subtract(camera).length() - .10);
    return (float) Math.min(scale, clearance / radius);
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post event) {
    enterWorld();
    if (level == null) {
      return;
    }
    VIEWS
        .entrySet()
        .removeIf(
            entry -> {
              Player player = level.getPlayerByUUID(entry.getKey());
              return player == null
                  || !EntropyModelAnimation.visible(player, Minecraft.getInstance())
                  || (entry.getValue().charge.stale(level.getGameTime())
                      && level.getGameTime() - entry.getValue().lastEvent > 80);
            });
  }

  private static void enterWorld() {
    ClientLevel current = Minecraft.getInstance().level;
    if (level != current) {
      VIEWS.clear();
      level = current;
    }
  }

  private static final class View {
    final EntropyCrystalPresentation.Charge charge = new EntropyCrystalPresentation.Charge();
    final List<Hit> hits = new ArrayList<>();
    double stackAt = -1000;
    double endAt = -1000;
    double lastEvent = -1000;
    double load;
  }

  private static final class Hit {
    final double started;
    final Vec3 direction;
    double weight;

    Hit(double started, Vec3 direction, double weight) {
      this.started = started;
      this.direction = direction;
      this.weight = weight;
    }
  }
}
