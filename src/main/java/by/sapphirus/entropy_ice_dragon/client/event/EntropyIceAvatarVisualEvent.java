package by.sapphirus.entropy_ice_dragon.client.event;

import by.dragonsurvivalteam.dragonsurvival.client.DragonSurvivalClient;
import by.dragonsurvivalteam.dragonsurvival.client.render.ClientDragonRenderer;
import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonRenderer;
import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.common.entity.DragonEntity;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAvatarService;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.util.Color;

/** Client-only avatar overlay and bounded particle-shell projection. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyIceAvatarVisualEvent {
  private static final int PARTICLE_INTERVAL_TICKS = 4;
  private static final int SHELL_PARTICLE_COUNT = 5;
  private static final double SHELL_SWAY_FRACTION = 0.125;
  private static final Set<Integer> VISIBLE_AVATARS = new HashSet<>();
  private static ClientLevel visualLevel;
  private static final DustParticleOptions LOW_DUST =
      new DustParticleOptions(new Vector3f(0.38F, 0.78F, 1.0F), 0.55F);
  private static final DustParticleOptions HIGH_DUST =
      new DustParticleOptions(new Vector3f(0.42F, 0.28F, 0.92F), 0.55F);
  private static AvatarShellDragonRenderer shellRenderer;

  private EntropyIceAvatarVisualEvent() {}

  public static void initializeRenderer(EntityRendererProvider.Context context) {
    shellRenderer = new AvatarShellDragonRenderer(context);
  }

  /** Drawn before the HUD so health, chat, menus, and debug text remain unobscured above it. */
  @SubscribeEvent
  public static void onRenderGui(RenderGuiEvent.Pre event) {
    Minecraft minecraft = Minecraft.getInstance();
    Player player = minecraft.player;
    if (!isVisibleAvatar(player, player) || minecraft.options.hideGui) {
      return;
    }

    boolean highEntropy = EntropyIceAvatarService.isHighEntropyVisual(player);
    var effect = player.getEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
    int remaining = effect == null ? 0 : Math.max(0, effect.getDuration());
    float debt = player.getData(EIDAttachments.ENTROPY_EXPERIENCE_VIEW).avatarDamage();
    GuiGraphics graphics = event.getGuiGraphics();
    if (minecraft.options.getCameraType().isFirstPerson()) {
      renderFrostEdges(graphics, highEntropy, remaining);
    }
    Component label = Component.translatable("hud.entropy_ice_dragon.avatar_debt",
        String.format(Locale.ROOT, "%.1f", debt),
        String.format(Locale.ROOT, "%.1f", remaining / 20.0));
    int color = remaining <= 100 ? 0xFFFFD17E : 0xFFC0E9FF;
    graphics.drawString(minecraft.font, label,
        Math.max(4, graphics.guiWidth() - minecraft.font.width(label) - 8), 58, color, true);
  }

  /** Edge-only frost: the crosshair and central view remain clear throughout the ability. */
  private static void renderFrostEdges(GuiGraphics graphics, boolean highEntropy, int remaining) {
    int width = graphics.guiWidth();
    int height = graphics.guiHeight();
    int rgb = highEntropy ? 0x916BDA : 0x80D6FF;
    double warning = remaining <= 100 ? 0.65 + 0.35 * Math.sin(System.nanoTime() / 2.5E8) : 0.65;
    double fade = Math.clamp(remaining / 20.0, 0.0, 1.0);
    for (int inset = 0; inset < 9; inset++) {
      int alpha = (int) ((9 - inset) * 5 * warning * fade);
      int color = (alpha << 24) | rgb;
      graphics.fill(inset, inset, width - inset, inset + 1, color);
      graphics.fill(inset, height - inset - 1, width - inset, height - inset, color);
      graphics.fill(inset, inset, inset + 1, height - inset, color);
      graphics.fill(width - inset - 1, inset, width - inset, height - inset, color);
    }
    int crystalColor = ((int) (90 * warning * fade) << 24) | rgb;
    for (int step = 0; step < 20; step++) {
      int x = 3 + step;
      int y = 3 + step / 2;
      graphics.fill(x, y, x + 2, y + 2, crystalColor);
      graphics.fill(width - x - 2, y, width - x, y + 2, crystalColor);
      graphics.fill(x, height - y - 2, x + 2, height - y, crystalColor);
      graphics.fill(width - x - 2, height - y - 2, width - x, height - y, crystalColor);
    }
  }

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    ClientLevel level = minecraft.level;
    Player observer = minecraft.player;
    if (visualLevel != level) {
      VISIBLE_AVATARS.clear();
      visualLevel = level;
    }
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
      if (avatar.tickCount % DragonVisualScale.particleInterval(avatar, PARTICLE_INTERVAL_TICKS)
          == 0) {
        spawnParticleShell(level, avatar, highEntropy);
      }
    }
    for (int previous : VISIBLE_AVATARS) {
      if (!visibleNow.contains(previous)
          && level.getEntity(previous) instanceof Player avatar
          && avatar.isAlive() && !avatar.isInvisibleTo(observer)
          && !avatar.hasEffect(EIDEffects.EXILE_EFFECT)
          && !avatar.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)) {
        spawnDeactivationBurst(level, avatar);
      }
    }
    VISIBLE_AVATARS.retainAll(visibleNow);
  }

  /**
   * Dragon Survival has rendered the base dragon by LOWEST; this pass adds temporal projections.
   */
  @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
  public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
    Minecraft minecraft = Minecraft.getInstance();
    Player avatar = event.getEntity();
    if (shellRenderer == null
        || !isVisibleAvatar(avatar, minecraft.player)
        || !DragonStateProvider.isDragon(avatar)
        || (avatar == minecraft.player && minecraft.options.getCameraType().isFirstPerson())) {
      return;
    }

    DragonEntity dragon = ClientDragonRenderer.getOrCreateDragon(avatar);
    if (dragon.renderingWasCancelled) {
      return;
    }

    renderAvatarShell(event, avatar, dragon);
  }

  private static void renderAvatarShell(
      RenderPlayerEvent.Pre event, Player avatar, DragonEntity dragon) {
    boolean highEntropy = EntropyIceAvatarService.isHighEntropyVisual(avatar);
    float phase = (avatar.tickCount + event.getPartialTick()) * 0.30F;
    var effect = avatar.getEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
    double envelope = effect == null ? 0.0 : Math.clamp(effect.getDuration() / 20.0, 0.0, 1.0);
    double amplitude = avatar.getBbWidth() * SHELL_SWAY_FRACTION * envelope;
    double x = Math.sin(phase) * amplitude;
    double z = Math.cos(phase * 0.89F) * amplitude * 0.82;
    Map<String, Vec3> bonePositions = DragonRenderer.BONE_POSITIONS.get(dragon.getId());
    Map<String, Vec3> previousBonePositions =
        bonePositions == null ? null : new HashMap<>(bonePositions);

    try {
      renderShellPass(
          event,
          dragon,
          Vec3.ZERO,
          1.012F,
          highEntropy ? Color.ofRGBA(132, 78, 246, (int) (94 * envelope))
              : Color.ofRGBA(92, 202, 255, (int) (88 * envelope)));
      renderShellPass(
          event,
          dragon,
          new Vec3(x, 0.008, z),
          1.018F,
          highEntropy ? Color.ofRGBA(158, 102, 255, (int) (36 * envelope))
              : Color.ofRGBA(126, 224, 255, (int) (34 * envelope)));
      renderShellPass(
          event,
          dragon,
          new Vec3(-x, -0.006, -z),
          1.022F,
          highEntropy ? Color.ofRGBA(116, 68, 226, (int) (30 * envelope))
              : Color.ofRGBA(74, 170, 246, (int) (30 * envelope)));
    } finally {
      if (previousBonePositions == null) {
        DragonRenderer.BONE_POSITIONS.remove(dragon.getId());
      } else {
        bonePositions.clear();
        bonePositions.putAll(previousBonePositions);
        DragonRenderer.BONE_POSITIONS.put(dragon.getId(), bonePositions);
      }
    }
  }

  private static void renderShellPass(
      RenderPlayerEvent.Pre event, DragonEntity dragon, Vec3 offset, float scale, Color color) {
    PoseStack poseStack = event.getPoseStack();
    poseStack.pushPose();
    try {
      poseStack.translate(offset.x, offset.y, offset.z);
      poseStack.scale(scale, scale, scale);
      shellRenderer.setColor(color);
      shellRenderer.render(
          dragon,
          event.getEntity().getViewYRot(event.getPartialTick()),
          event.getPartialTick(),
          poseStack,
          event.getMultiBufferSource(),
          event.getPackedLight());
    } finally {
      poseStack.popPose();
    }
  }

  private static void spawnParticleShell(ClientLevel level, Player avatar, boolean highEntropy) {
    DustParticleOptions dust = highEntropy ? HIGH_DUST : LOW_DUST;
    ParticleOptions accent = highEntropy ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.SNOWFLAKE;
    double radius =
        Math.max(
            0.35 * DragonVisualScale.particleRangeMultiplier(avatar), avatar.getBbWidth() * 0.62);
    double basePhase = avatar.tickCount * 0.11;
    int particleCount = DragonVisualScale.particleCount(avatar, SHELL_PARTICLE_COUNT);

    for (int index = 0; index < particleCount; index++) {
      double angle = basePhase + index * Math.PI * 2.0 / particleCount;
      double heightFraction = particleCount == 1 ? 0.52 : 0.18 + index * 0.68 / (particleCount - 1);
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
    double radius =
        Math.max(
            0.45 * DragonVisualScale.particleRangeMultiplier(avatar), avatar.getBbWidth() * 0.78);
    int particleCount = DragonVisualScale.particleCount(avatar, 18);
    for (int index = 0; index < particleCount; index++) {
      double angle = index * Math.PI * 2.0 / particleCount;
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

  private static void spawnDeactivationBurst(ClientLevel level, Player avatar) {
    Vec3 center = avatar.position().add(0.0, avatar.getBbHeight() * 0.55, 0.0);
    double radius = Math.max(0.35, avatar.getBbWidth() * 0.7);
    for (int index = 0; index < 12; index++) {
      double angle = index * Math.PI / 6.0;
      Vec3 radial = new Vec3(Math.cos(angle), (index % 3 - 1) * 0.3, Math.sin(angle));
      Vec3 point = center.add(radial.scale(radius));
      Vec3 motion = radial.scale(-0.05);
      level.addParticle(LOW_DUST, point.x, point.y, point.z, motion.x, motion.y, motion.z);
    }
  }

  private static boolean isVisibleAvatar(Player avatar, Player observer) {
    return avatar != null
        && observer != null
        && avatar.isAlive()
        && !avatar.isRemoved()
        && !avatar.isInvisibleTo(observer)
        && !avatar.hasEffect(EIDEffects.EXILE_EFFECT)
        && EntropyIceAvatarService.hasSyncedVisual(avatar);
  }

  private static final class AvatarShellDragonRenderer extends DragonRenderer {
    private Color shellColor = Color.ofRGBA(92, 202, 255, 88);

    private AvatarShellDragonRenderer(EntityRendererProvider.Context context) {
      super(context, DragonSurvivalClient.DRAGON_MODEL);
      this.shadowRadius = 0.0F;
      this.getRenderLayers().clear();
    }

    private void setColor(Color color) {
      this.shellColor = color;
    }

    @Override
    public Color getRenderColor(DragonEntity animatable, float partialTick, int packedLight) {
      return this.shellColor;
    }

    @Override
    public @Nullable RenderType getRenderType(
        DragonEntity animatable,
        ResourceLocation texture,
        @Nullable MultiBufferSource bufferSource,
        float partialTick) {
      return RenderType.itemEntityTranslucentCull(texture);
    }
  }
}
