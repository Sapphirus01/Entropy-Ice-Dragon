package by.sapphirus.entropy_ice_dragon.entity.client;

import by.dragonsurvivalteam.dragonsurvival.client.DragonSurvivalClient;
import by.dragonsurvivalteam.dragonsurvival.client.render.ClientDragonRenderer;
import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonRenderer;
import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.common.entity.DragonEntity;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MovementData;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import software.bernie.geckolib.util.Color;

/** Renders an isolated, tinted copy of a player's current Dragon Survival model. */
public final class TemporalDragonProjectionRenderer {
  private final TintedDragonRenderer renderer;

  public TemporalDragonProjectionRenderer(EntityRendererProvider.Context context) {
    this(context, texture -> RenderType.entityTranslucentEmissive(texture, false));
  }

  public TemporalDragonProjectionRenderer(
      EntityRendererProvider.Context context, Function<ResourceLocation, RenderType> renderType) {
    this.renderer = new TintedDragonRenderer(context, renderType);
  }

  public void render(
      Player owner,
      float horizontalYaw,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight,
      float scale,
      Color color) {
    if (!owner.isAlive() || owner.isRemoved() || !DragonStateProvider.isDragon(owner)) {
      return;
    }

    DragonEntity dragon = ClientDragonRenderer.getOrCreateDragon(owner);
    render(
        owner,
        dragon,
        horizontalYaw,
        partialTick,
        poseStack,
        bufferSource,
        packedLight,
        scale,
        color);
  }

  /** Renders a caller-owned dragon instance so transient animations do not alter the player. */
  public void render(
      Player owner,
      DragonEntity dragon,
      float horizontalYaw,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight,
      float scale,
      Color color) {
    render(
        owner,
        dragon,
        horizontalYaw,
        0.0F,
        partialTick,
        poseStack,
        bufferSource,
        packedLight,
        scale,
        color);
  }

  /**
   * Applies pitch around the dragon's yaw-rotated local X axis before Dragon Survival applies its
   * internal body-yaw transform.
   */
  public void render(
      Player owner,
      DragonEntity dragon,
      float horizontalYaw,
      float bodyPitch,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight,
      float scale,
      Color color) {
    if (!owner.isAlive() || owner.isRemoved() || !DragonStateProvider.isDragon(owner)) {
      return;
    }

    MovementData movement = MovementData.getData(owner);
    double previousHeadYaw = movement.headYaw;
    double previousHeadPitch = movement.headPitch;
    double previousBodyYaw = movement.bodyYaw;
    MovementPoseHistory previousMovementHistory = MovementPoseHistory.capture(movement);
    float previousMovementXRot = movement.prevXRot;
    float previousMovementZRot = movement.prevZRot;
    float previousDragonXRot = dragon.prevXRot;
    float previousDragonZRot = dragon.prevZRot;
    boolean previousInventoryState = dragon.isInInventory;
    Map<String, Vec3> ownerBonePositions = DragonRenderer.BONE_POSITIONS.get(dragon.getId());
    Map<String, Vec3> previousBonePositions =
        ownerBonePositions == null ? null : new HashMap<>(ownerBonePositions);

    poseStack.pushPose();
    try {
      movement.headYaw = 0.0;
      movement.headPitch = 0.0;
      movement.bodyYaw = horizontalYaw;
      MovementPoseHistory.apply(movement, 0.0, 0.0, horizontalYaw);
      movement.prevXRot = 0.0F;
      movement.prevZRot = 0.0F;
      dragon.prevXRot = 0.0F;
      dragon.prevZRot = 0.0F;
      dragon.isInInventory = true;

      if (Math.abs(bodyPitch) > 1.0E-3F) {
        float yawRadians = (float) Math.toRadians(horizontalYaw);
        poseStack.mulPose(
            new Quaternionf()
                .rotationAxis(
                    (float) Math.toRadians(-bodyPitch),
                    Mth.cos(yawRadians),
                    0.0F,
                    Mth.sin(yawRadians)));
      }
      poseStack.scale(scale, scale, scale);
      this.renderer.setColor(color);
      this.renderer.render(
          dragon, horizontalYaw, partialTick, poseStack, bufferSource, packedLight);
    } finally {
      poseStack.popPose();
      movement.headYaw = previousHeadYaw;
      movement.headPitch = previousHeadPitch;
      movement.bodyYaw = previousBodyYaw;
      movement.prevXRot = previousMovementXRot;
      movement.prevZRot = previousMovementZRot;
      dragon.prevXRot = previousDragonXRot;
      dragon.prevZRot = previousDragonZRot;
      dragon.isInInventory = previousInventoryState;
      if (previousBonePositions == null) {
        DragonRenderer.BONE_POSITIONS.remove(dragon.getId());
      } else {
        ownerBonePositions.clear();
        ownerBonePositions.putAll(previousBonePositions);
        DragonRenderer.BONE_POSITIONS.put(dragon.getId(), ownerBonePositions);
      }
      previousMovementHistory.restore(movement);
    }
  }

  /** Keeps the previous-angle snapshot isolated across Dragon Survival's frame-to-tick rename. */
  private record MovementPoseHistory(double headYaw, double headPitch, double bodyYaw) {
    private static final Field HEAD_YAW = resolveField("headYawLastTick", "headYawLastFrame");
    private static final Field HEAD_PITCH = resolveField("headPitchLastTick", "headPitchLastFrame");
    private static final Field BODY_YAW = resolveField("bodyYawLastTick", "bodyYawLastFrame");

    private static MovementPoseHistory capture(MovementData movement) {
      try {
        return new MovementPoseHistory(
            HEAD_YAW.getDouble(movement),
            HEAD_PITCH.getDouble(movement),
            BODY_YAW.getDouble(movement));
      } catch (IllegalAccessException exception) {
        throw new IllegalStateException("Cannot read Dragon Survival movement history", exception);
      }
    }

    private void restore(MovementData movement) {
      apply(movement, this.headYaw, this.headPitch, this.bodyYaw);
    }

    private static void apply(
        MovementData movement, double headYaw, double headPitch, double bodyYaw) {
      try {
        HEAD_YAW.setDouble(movement, headYaw);
        HEAD_PITCH.setDouble(movement, headPitch);
        BODY_YAW.setDouble(movement, bodyYaw);
      } catch (IllegalAccessException exception) {
        throw new IllegalStateException("Cannot write Dragon Survival movement history", exception);
      }
    }

    private static Field resolveField(String tickName, String frameName) {
      for (String name : new String[] {tickName, frameName}) {
        try {
          Field field = MovementData.class.getField(name);
          if (field.getType() == double.class) {
            return field;
          }
        } catch (NoSuchFieldException ignored) {
          // Older Dragon Survival versions keep these public doubles under the frame name.
        }
      }
      throw new IllegalStateException("Unsupported Dragon Survival movement history: " + tickName);
    }
  }

  private static final class TintedDragonRenderer extends DragonRenderer {
    private Color color = Color.ofRGBA(98, 210, 255, 96);
    private final Function<ResourceLocation, RenderType> renderType;

    private TintedDragonRenderer(
        EntityRendererProvider.Context context, Function<ResourceLocation, RenderType> renderType) {
      super(context, DragonSurvivalClient.DRAGON_MODEL);
      this.renderType = renderType;
      this.shadowRadius = 0.0F;
      this.getRenderLayers().clear();
    }

    private void setColor(Color color) {
      this.color = color;
    }

    @Override
    public Color getRenderColor(DragonEntity animatable, float partialTick, int packedLight) {
      return this.color;
    }

    @Override
    public @Nullable RenderType getRenderType(
        DragonEntity animatable,
        ResourceLocation texture,
        @Nullable MultiBufferSource bufferSource,
        float partialTick) {
      return this.renderType.apply(texture);
    }
  }
}
