package by.sapphirus.entropy_ice_dragon.entity.client;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingMirrorImageItemDisplayEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.util.Color;

/** Renders a smaller, translucent copy of the owning player's current Dragon Survival model. */
public class OrbitingMirrorImageItemDisplayRenderer
    extends EntityRenderer<OrbitingMirrorImageItemDisplayEntity> {
  private static final float PROJECTION_SCALE = 0.55F;

  private final TemporalDragonProjectionRenderer projectionRenderer;

  public OrbitingMirrorImageItemDisplayRenderer(EntityRendererProvider.Context context) {
    super(context);
    this.shadowRadius = 0.0F;
    this.projectionRenderer =
        new TemporalDragonProjectionRenderer(
            context, TimelineProjectionRenderTypes::translucentEmissive);
  }

  @Override
  public void render(
      OrbitingMirrorImageItemDisplayEntity projection,
      float entityYaw,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight) {
    Player owner = projection.resolveOwner();
    if (owner == null
        || !owner.isAlive()
        || owner.isRemoved()
        || !DragonStateProvider.isDragon(owner)) {
      return;
    }

    float horizontalYaw = owner.getViewYRot(partialTick);
    float formation = projection.materialization(partialTick);
    if (!EntropyTimelineCrystalRenderer.beginProjection(
        projection, owner, partialTick, formation)) {
      return;
    }
    Color color =
        projection.highEntropy()
            ? Color.ofRGBA(158, 64, 238, (int) (168 * formation))
            : Color.ofRGBA(70, 190, 255, (int) (156 * formation));
    this.projectionRenderer.render(
        owner,
        horizontalYaw,
        partialTick,
        poseStack,
        bufferSource,
        packedLight,
        PROJECTION_SCALE * (0.65F + 0.35F * formation),
        color);
    EntropyTimelineCrystalRenderer.renderProjection(
        projection, owner, partialTick, formation, poseStack, bufferSource, packedLight);
  }

  @Override
  public @NotNull ResourceLocation getTextureLocation(
      @NotNull OrbitingMirrorImageItemDisplayEntity entity) {
    return InventoryMenu.BLOCK_ATLAS;
  }
}
