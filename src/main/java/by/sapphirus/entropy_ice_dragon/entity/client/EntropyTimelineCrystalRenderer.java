package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingMirrorImageItemDisplayEntity;
import by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload;
import by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload.Kind;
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
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import software.bernie.geckolib.util.Color;

/** Branch crystals and explicitly confirmed endings. Entity disappearance alone does nothing. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyTimelineCrystalRenderer {
  private static final ResourceLocation ABILITY =
      Entropy_ice_dragon.dragonSurvivalId("entropy_ice_timeline");
  private static final Map<UUID, EntropyCrystalPresentation.Charge> CHARGES = new HashMap<>();
  private static final Map<Key, Seen> SEEN = new HashMap<>();
  private static final Map<Integer, Double> SUPPRESSED = new HashMap<>();
  private static final List<Tail> TAILS = new ArrayList<>();
  private static ClientLevel level;
  private static TemporalDragonProjectionRenderer ghostRenderer;

  private EntropyTimelineCrystalRenderer() {}

  public static void initialize(EntityRendererProvider.Context context) {
    ghostRenderer =
        new TemporalDragonProjectionRenderer(
            context, TimelineProjectionRenderTypes::translucentEmissive);
  }

  public static void accept(Player player, EntropyDefenseVisualPayload packet) {
    enterWorld();
    if (level == null
        || player.level() != level
        || !EntropyModelAnimation.visible(player, Minecraft.getInstance())) {
      return;
    }
    double now = level.getGameTime();
    if (packet.kind() == Kind.TIMELINE_CHARGE || packet.kind() == Kind.TIMELINE_CANCEL) {
      if (player != Minecraft.getInstance().player) {
        var charge =
            CHARGES.computeIfAbsent(
                player.getUUID(), key -> new EntropyCrystalPresentation.Charge());
        if (packet.kind() == Kind.TIMELINE_CHARGE) {
          charge.snapshot(packet.castEpoch(), packet.castElapsed(), packet.castDuration(), now);
        } else {
          charge.cancel(packet.castEpoch(), now);
        }
      }
      return;
    }
    if (packet.kind() == Kind.TIMELINE_START) {
      CHARGES
          .computeIfAbsent(player.getUUID(), key -> new EntropyCrystalPresentation.Charge())
          .succeed(now, packet.castEpoch());
      // Recasts can reuse an existing display index; its visual birth must restart as well.
      for (var entity : level.entitiesForRendering()) {
        if (entity instanceof OrbitingMirrorImageItemDisplayEntity projection
            && projection.ownerUuid().filter(player.getUUID()::equals).isPresent()) {
          projection.restartCrystalFormation();
          SUPPRESSED.remove(projection.getId());
        }
      }
      return;
    }
    for (var branch : packet.branches()) {
      Key key = new Key(player.getUUID(), branch.index());
      Seen seen = SEEN.get(key);
      boolean selected =
          packet.kind() == Kind.TIMELINE_ESCAPE && branch.index() == packet.selected();
      Vec3 position = branch.position().add(0, -.6, 0);
      boolean fresh =
          seen != null && now - seen.when <= 3 && seen.position.distanceToSqr(position) <= 9;
      if (fresh) {
        // The selected marker belongs to the authoritative branch, not its lagging client orbit.
        if (!selected) {
          position = seen.position;
        }
        // A replacement can retain the same display ID. Its new live branch stays visible.
        if (packet.kind() != Kind.TIMELINE_REPLACE) {
          SUPPRESSED.put(seen.entityId, now + 10);
        }
      }
      if (TAILS.size() >= 128) {
        TAILS.removeFirst();
      }
      TAILS.add(
          new Tail(
              player.getUUID(),
              branch.index(),
              position,
              fresh ? seen.yaw : branch.yaw(),
              now,
              packet.kind(),
              packet.high(),
              selected,
              fresh && !selected && packet.kind() != Kind.TIMELINE_REPLACE,
              fresh ? seen.formation : 1,
              fresh ? seen.crystalFormation : 1));
      SEEN.remove(key);
    }
  }

  /** Invoked by the live ghost renderer with its exact dispatcher transform. */
  public static boolean beginProjection(
      OrbitingMirrorImageItemDisplayEntity projection,
      Player owner,
      float partial,
      float formation) {
    enterWorld();
    Minecraft minecraft = Minecraft.getInstance();
    if (level == null) {
      return true;
    }
    double now = level.getGameTime() + partial;
    Double until = SUPPRESSED.get(projection.getId());
    if (until != null && now < until) {
      return false;
    }
    // Bound only the new crystal/tail cache; keep the original ghost's render distance intact.
    if (EntropyModelAnimation.visible(owner, minecraft)) {
      Vec3 point =
          new Vec3(
              Mth.lerp(partial, projection.xOld, projection.getX()),
              Mth.lerp(partial, projection.yOld, projection.getY()),
              Mth.lerp(partial, projection.zOld, projection.getZ()));
      SEEN.put(
          new Key(owner.getUUID(), projection.projectionIndex()),
          new Seen(
              point,
              owner.getViewYRot(partial),
              now,
              projection.getId(),
              formation,
              projection.crystalMaterialization(partial)));
    }
    return true;
  }

  public static void renderProjection(
      OrbitingMirrorImageItemDisplayEntity projection,
      Player owner,
      float partial,
      float formation,
      PoseStack poses,
      MultiBufferSource buffers,
      int light) {
    if (!EntropyModelAnimation.visible(owner, Minecraft.getInstance())) {
      return;
    }
    formation = projection.crystalMaterialization(partial);
    double time = owner.level().getGameTime() + partial;
    double phase = time * .065 + projection.projectionIndex() * 2.399963;
    float scale = modelScale(owner);
    poses.pushPose();
    try {
      poses.mulPose(Axis.YP.rotationDegrees(-owner.getViewYRot(partial)));
      poses.translate(owner.getBbWidth() * .17, owner.getBbHeight() * .23, 0);
      poses.mulPose(Axis.YP.rotationDegrees((float) (70 * (1 - formation))));
      poses.mulPose(Axis.ZP.rotationDegrees((float) (Math.sin(phase) * 3 * formation)));
      float size = scale * formation;
      poses.scale(size, size, size);
      double open = EntropyModelAnimation.spring(formation * 1.1);
      double gap = .08 + .035 * open + Math.sin(phase) * .008 * formation;
      boolean detailed =
          Minecraft.getInstance().player != null
              && projection.distanceToSqr(Minecraft.getInstance().player) < 32 * 32;
      crystal(poses, buffers, light, gap, (1 - open) * 35, projection.highEntropy(), detailed);
    } finally {
      poses.popPose();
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
    PoseStack poses = event.getPoseStack();
    MultiBufferSource buffers = minecraft.renderBuffers().bufferSource();
    Vec3 camera = event.getCamera().getPosition();
    for (Player player : level.players()) {
      if (!EntropyModelAnimation.visible(player, minecraft)) {
        CHARGES.remove(player.getUUID());
        continue;
      }
      var charge =
          CHARGES.computeIfAbsent(player.getUUID(), key -> new EntropyCrystalPresentation.Charge());
      charge.observe(player, ABILITY, partial, now);
      double show = charge.visibility(now);
      if (show < .001
          || charge.progress <= 0
          || !EntropyCrystalPresentation.visible(player, minecraft)) {
        continue;
      }
      double finish = charge.completion(now);
      double progress = charge.progress + (1 - charge.progress) * finish;
      Vec3 forward = EntropyCrystalPresentation.forward(player, partial);
      Vec3 right = new Vec3(forward.z, 0, -forward.x);
      Vec3 point =
          EntropyCrystalPresentation.chest(player, partial)
              .add(right.scale(player.getBbWidth() * .75))
              .subtract(forward.scale(player.getBbWidth() * .25));
      poses.pushPose();
      try {
        EntropyCrystalPresentation.at(poses, point, camera);
        EntropyModelAnimation.face(poses, forward);
        poses.mulPose(
            Axis.YP.rotationDegrees(
                (float) (75 * (1 - EntropyCrystalPresentation.smooth(progress)))));
        float size =
            (float)
                (modelScale(player) * 1.3 * show * EntropyCrystalPresentation.smooth(progress * 5));
        poses.scale(size, size, size);
        double open = EntropyModelAnimation.spring(Math.max(0, progress - .25) / .75);
        crystal(
            poses, buffers, LightTexture.FULL_BRIGHT, .025 + .12 * open, -18 * open, false, true);
      } finally {
        poses.popPose();
      }
    }
    for (Tail tail : TAILS) {
      Player player = level.getPlayerByUUID(tail.owner);
      if (player == null || !EntropyModelAnimation.visible(player, minecraft)) {
        continue;
      }
      double age = now - tail.started;
      double duration = tail.kind == Kind.TIMELINE_CONSUME ? 8 : 10;
      if (age < 0 || age >= duration || tail.position.distanceToSqr(camera) > 64 * 64) {
        continue;
      }
      double fold = EntropyCrystalPresentation.smooth(age / duration);
      double disappear = EntropyCrystalPresentation.smooth((age - 2) / (duration - 2));
      poses.pushPose();
      try {
        EntropyCrystalPresentation.at(poses, tail.position, camera);
        // Only a recently visible removed ghost gets one short stationary silhouette.
        if (tail.ghost && ghostRenderer != null && age < 6) {
          float alpha = tail.formation * (float) (1 - EntropyCrystalPresentation.smooth(age / 6));
          Color tint =
              tail.high
                  ? Color.ofRGBA(158, 64, 238, (int) (140 * alpha))
                  : Color.ofRGBA(70, 190, 255, (int) (130 * alpha));
          ghostRenderer.render(
              player,
              tail.yaw,
              partial,
              poses,
              buffers,
              LightTexture.FULL_BRIGHT,
              .55F * (.65F + .35F * tail.formation),
              tint);
        }
        poses.mulPose(Axis.YP.rotationDegrees(-tail.yaw));
        poses.translate(player.getBbWidth() * .17, player.getBbHeight() * .23, 0);
        float size = (float) (modelScale(player) * tail.crystalFormation * (1 - disappear));
        poses.scale(size, size, size);
        double gap;
        double angle;
        if (tail.kind == Kind.TIMELINE_CONSUME) {
          double squeeze = EntropyCrystalPresentation.smooth(age / 1.5);
          double fracture = EntropyCrystalPresentation.smooth((age - 1.5) / 4.5);
          gap = .11 * (1 - squeeze) + fracture * .40;
          angle = fracture * 70;
        } else {
          gap = .11 * (1 - fold);
          angle = tail.selected ? -16 * Math.sin(fold * Math.PI) : -12 * fold;
        }
        crystal(poses, buffers, LightTexture.FULL_BRIGHT, gap, angle, tail.high, true);
      } finally {
        poses.popPose();
      }
    }
  }

  private static float modelScale(Player owner) {
    return .85F * DragonVisualScale.modelRelativeTo(owner, DragonVisualScale.SCALE_AT_GROWTH_50);
  }

  private static void crystal(
      PoseStack poses,
      MultiBufferSource buffers,
      int light,
      double gap,
      double angle,
      boolean high,
      boolean detailed) {
    EntropySkillModels.render(
        EntropySkillModels.Part.TIMELINE_CORE,
        poses,
        buffers,
        high ? LightTexture.FULL_BRIGHT : light);
    if (!detailed) {
      return;
    }
    for (int side : new int[] {-1, 1}) {
      poses.pushPose();
      try {
        poses.translate(side * gap, high ? side * .018 : 0, 0);
        poses.mulPose(Axis.ZP.rotationDegrees((float) (-side * angle)));
        if (side < 0) {
          poses.mulPose(Axis.YP.rotationDegrees(180));
        }
        EntropySkillModels.render(EntropySkillModels.Part.TIMELINE_PRONG, poses, buffers, light);
      } finally {
        poses.popPose();
      }
    }
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post event) {
    enterWorld();
    if (level == null) {
      return;
    }
    double now = level.getGameTime();
    SEEN.entrySet().removeIf(entry -> now - entry.getValue().when > 4);
    SUPPRESSED.values().removeIf(until -> now >= until);
    TAILS.removeIf(
        tail -> {
          Player player = level.getPlayerByUUID(tail.owner);
          return now - tail.started > 12
              || player == null
              || !EntropyModelAnimation.visible(player, Minecraft.getInstance());
        });
    CHARGES
        .entrySet()
        .removeIf(
            entry -> {
              Player player = level.getPlayerByUUID(entry.getKey());
              return entry.getValue().stale(now)
                  || player == null
                  || !EntropyModelAnimation.visible(player, Minecraft.getInstance());
            });
  }

  private static void enterWorld() {
    ClientLevel current = Minecraft.getInstance().level;
    if (current != level) {
      SEEN.clear();
      SUPPRESSED.clear();
      TAILS.clear();
      CHARGES.clear();
      level = current;
    }
  }

  private record Key(UUID owner, int index) {}

  private record Seen(
      Vec3 position,
      float yaw,
      double when,
      int entityId,
      float formation,
      float crystalFormation) {}

  private record Tail(
      UUID owner,
      int index,
      Vec3 position,
      float yaw,
      double started,
      Kind kind,
      boolean high,
      boolean selected,
      boolean ghost,
      float formation,
      float crystalFormation) {}
}
