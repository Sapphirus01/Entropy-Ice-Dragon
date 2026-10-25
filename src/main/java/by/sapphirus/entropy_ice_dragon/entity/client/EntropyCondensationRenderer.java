package by.sapphirus.entropy_ice_dragon.entity.client;

import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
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

/** Fragment-to-crystal crafting; only a server completion message can reveal the product count. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyCondensationRenderer {
  private static final ResourceLocation ABILITY =
      Entropy_ice_dragon.dragonSurvivalId("entropy_ice_condensation");
  private static final Map<UUID, Formation> FORMATIONS = new HashMap<>();
  private static ClientLevel visualLevel;

  private EntropyCondensationRenderer() {}

  public static void onCompleted(Player player, boolean chaos, int count, boolean dropped) {
    enterWorld(Minecraft.getInstance().level);
    if (visualLevel == null || player.level() != visualLevel) {
      return;
    }
    double now = time(0);
    Formation form = FORMATIONS.computeIfAbsent(player.getUUID(), id -> new Formation());
    if (form.lastSeen < now - 8) {
      form.progress = 0.85;
    }
    form.completed = now;
    form.lastSeen = now;
    form.chaos = chaos;
    form.count = count;
    form.dropped = dropped;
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
    double now = time(partial);
    for (Player player : visualLevel.players()) {
      if (!EntropyModelAnimation.visible(player, minecraft)) {
        FORMATIONS.remove(player.getUUID());
        continue;
      }
      var casting = MagicData.getData(player).getCurrentlyCasting();
      boolean charging =
          casting != null
              && ABILITY.equals(casting.location())
              && casting.getCurrentTick() >= 0
              && casting.getCurrentTick() < 20;
      Formation form = FORMATIONS.get(player.getUUID());
      if (charging
          && (form == null
              || (casting.getCurrentTick() < form.lastTick && now - form.completed > 8))) {
        form = new Formation();
        form.chaos = EntropyAttachmentHandler.getEntropy(player) >= 17;
        FORMATIONS.put(player.getUUID(), form);
      }
      if (form == null) {
        continue;
      }
      if (charging && form.completed < 0) {
        form.lastTick = casting.getCurrentTick();
        form.lastSeen = now;
        form.progress = (form.lastTick + partial) / 20.0;
      }
      double finish = form.completed < 0 ? -1 : now - form.completed;
      double cancel = charging || finish >= 0 ? 0 : now - form.lastSeen;
      if (finish >= 10 || cancel >= 6) {
        FORMATIONS.remove(player.getUUID());
        continue;
      }
      render(player, form, finish, cancel, partial, event, minecraft);
    }
  }

  private static void render(
      Player player,
      Formation form,
      double finish,
      double cancel,
      float partial,
      RenderLevelStageEvent event,
      Minecraft minecraft) {
    boolean firstPerson =
        player == minecraft.player && minecraft.options.getCameraType().isFirstPerson();
    float scale =
        firstPerson
            ? 0.65F
            : DragonVisualScale.modelRelativeTo(player, DragonVisualScale.SCALE_AT_GROWTH_50);
    double progress =
        finish < 0
            ? form.progress
            : form.progress + (1 - form.progress) * EntropyModelAnimation.smooth(finish / 2.0);
    double collect = EntropyModelAnimation.smooth((progress - 0.20) / 0.65);
    double end = finish < 0 ? 0 : EntropyModelAnimation.smooth((finish - 3) / 7.0);
    double visibility = (1 - end) * (1 - EntropyModelAnimation.smooth(cancel / 6.0));
    Vec3 forward = player.getViewVector(partial).normalize();
    Vec3 point =
        EntropyOrderMissileChargeRenderer.mouth(player, partial, forward)
            .subtract(event.getCamera().getPosition());
    PoseStack poses = event.getPoseStack();
    poses.pushPose();
    try {
      poses.translate(point.x, point.y, point.z);
      EntropyModelAnimation.face(poses, forward);
      poses.scale(scale, scale, scale);
      // Separate crafting from an aimed projectile and leave the crosshair unobstructed.
      poses.translate(0.72, -0.45 - (form.dropped ? end * 0.30 : 0), 0.25 - end * 0.25);
      MultiBufferSource buffers = minecraft.renderBuffers().bufferSource();
      int light = minecraft.getEntityRenderDispatcher().getPackedLightCoords(player, partial);
      for (int index = 0; index < 6; index++) {
        double t = Math.clamp(progress * 1.35 - index * 0.025, 0, 1);
        double angle = index * Math.PI / 3 + progress * 7.0 * (1 - collect * 0.45);
        double radius = 0.64 * (1 - collect) + 0.045 + cancel * 0.025;
        double y = (index % 2 == 0 ? 0.28 : -0.28) * (1 - collect);
        poses.pushPose();
        try {
          poses.translate(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
          poses.mulPose(Axis.YP.rotation((float) -angle));
          poses.mulPose(Axis.ZP.rotationDegrees((float) (60 * (1 - collect))));
          float size =
              (float)
                  (0.45
                      * EntropyModelAnimation.smooth(t * 4)
                      * (1 - EntropyModelAnimation.smooth((progress - 0.65) / 0.32))
                      * visibility);
          poses.scale(size, size, size);
          if (size > 0.002F) {
            EntropySkillModels.render(EntropySkillModels.Part.FRAGMENT, poses, buffers, light);
          }
        } finally {
          poses.popPose();
        }
      }
      double growth = EntropyModelAnimation.smooth((progress - 0.36) / 0.58);
      int count = finish < 0 ? 1 : form.count;
      for (int index = 0; index < count; index++) {
        double split = finish < 0 ? 0 : EntropyModelAnimation.smooth(finish / 4.0);
        poses.pushPose();
        try {
          poses.translate((index - (count - 1) * 0.5) * 0.14 * split, 0, index * 0.025 * split);
          poses.mulPose(Axis.ZP.rotationDegrees((float) (10 * (1 - collect))));
          poses.mulPose(Axis.YP.rotation((float) (progress * 3.2 * (1 - collect))));
          float size = (float) (0.64 * growth * visibility * (1 - 0.25 * split));
          poses.scale(size, size, size);
          if (size > 0.002F) {
            EntropySkillModels.render(
                form.chaos ? EntropySkillModels.Part.CHAOS_ICICLE : EntropySkillModels.Part.ICICLE,
                poses,
                buffers,
                light);
          }
        } finally {
          poses.popPose();
        }
      }
    } finally {
      poses.popPose();
    }
  }

  @SubscribeEvent
  public static void onTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    enterWorld(minecraft.level);
    if (visualLevel != null && !minecraft.isPaused()) {
      FORMATIONS
          .entrySet()
          .removeIf(
              entry -> {
                Player player = visualLevel.getPlayerByUUID(entry.getKey());
                return player == null
                    || !EntropyModelAnimation.visible(player, minecraft)
                    || time(0) - entry.getValue().lastSeen > 24;
              });
    }
  }

  private static double time(float partial) {
    return visualLevel == null ? 0 : visualLevel.getGameTime() + partial;
  }

  private static void enterWorld(ClientLevel level) {
    if (visualLevel != level) {
      FORMATIONS.clear();
      visualLevel = level;
    }
  }

  private static final class Formation {
    private int lastTick;
    private double lastSeen = -1000;
    private double progress;
    private double completed = -1;
    private boolean chaos;
    private int count = 1;
    private boolean dropped;
  }
}
