package by.sapphirus.entropy_ice_dragon.entity.client;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyLivingProjectionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.util.Color;

/** Renders independently tracked exile projections and fixed-position acceleration snapshots. */
public final class EntropyLivingProjectionRenderer
    extends EntityRenderer<EntropyLivingProjectionEntity> {
  private final TemporalDragonProjectionRenderer dragonRenderer;
  private final TemporalLivingProjectionRenderer livingRenderer =
      new TemporalLivingProjectionRenderer();

  public EntropyLivingProjectionRenderer(EntityRendererProvider.Context context) {
    super(context);
    this.shadowRadius = 0.0F;
    this.dragonRenderer = new TemporalDragonProjectionRenderer(context);
  }

  @Override
  public void render(
      EntropyLivingProjectionEntity projection,
      float entityYaw,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight) {
    Entity targetEntity = projection.level().getEntity(projection.targetEntityId());
    if (!(targetEntity instanceof LivingEntity target) || !target.isAlive() || target.isRemoved()) {
      return;
    }

    Minecraft minecraft = Minecraft.getInstance();
    if (target == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
      return;
    }

    int[] rgba = color(projection, partialTick);
    if (rgba[3] <= 0) {
      return;
    }
    float yaw =
        projection.isExileProjection()
            ? Mth.rotLerp(partialTick, projection.yRotO, projection.getYRot())
            : projection.capturedYaw();
    if (target instanceof Player player && DragonStateProvider.isDragon(player)) {
      this.dragonRenderer.render(
          player,
          yaw,
          partialTick,
          poseStack,
          bufferSource,
          packedLight,
          1.0F,
          Color.ofRGBA(rgba[0], rgba[1], rgba[2], rgba[3]));
      return;
    }

    this.livingRenderer.render(
        target,
        yaw,
        partialTick,
        poseStack,
        bufferSource,
        1.0F,
        argb(rgba[3], rgba[0], rgba[1], rgba[2]));
  }

  @Override
  public @NotNull ResourceLocation getTextureLocation(
      @NotNull EntropyLivingProjectionEntity entity) {
    return InventoryMenu.BLOCK_ATLAS;
  }

  private static int[] color(EntropyLivingProjectionEntity projection, float partialTick) {
    if (projection.isExileProjection()) {
      int[] alphaByIndex = {76, 108, 76};
      float pulse =
          0.94F
              + 0.06F
                  * Mth.sin(
                      (projection.tickCount + partialTick) * 0.19F
                          + projection.projectionIndex() * 1.7F);
      return new int[] {
        116, 205, 255, Math.max(1, Math.round(alphaByIndex[projection.projectionIndex()] * pulse))
      };
    }

    float progress =
        Math.clamp(
            (projection.tickCount + partialTick)
                / EntropyLivingProjectionEntity.ACCELERATION_LIFETIME_TICKS,
            0.0F,
            1.0F);
    float fade = 1.0F - smoothstep(progress);
    int alpha = Math.max(0, Math.round(94.0F * fade));
    return switch (projection.entropyBand()) {
      case LOW -> new int[] {116, 220, 255, alpha};
      case NORMAL -> new int[] {72, 132, 246, alpha};
      case HIGH -> new int[] {142, 76, 236, alpha};
    };
  }

  private static float smoothstep(float value) {
    float clamped = Math.clamp(value, 0.0F, 1.0F);
    return clamped * clamped * (3.0F - 2.0F * clamped);
  }

  private static int argb(int alpha, int red, int green, int blue) {
    return ((alpha & 0xFF) << 24) | ((red & 0xFF) << 16) | ((green & 0xFF) << 8) | (blue & 0xFF);
  }
}
