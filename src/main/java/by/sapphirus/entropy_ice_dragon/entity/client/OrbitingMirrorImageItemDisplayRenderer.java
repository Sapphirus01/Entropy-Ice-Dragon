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
  private static final Color LOW_ENTROPY_COLOR = Color.ofRGBA(98, 210, 255, 96);
  private static final Color HIGH_ENTROPY_COLOR = Color.ofRGBA(142, 86, 255, 104);

  private final TemporalDragonProjectionRenderer projectionRenderer;

  public OrbitingMirrorImageItemDisplayRenderer(EntityRendererProvider.Context context) {
    super(context);
    this.shadowRadius = 0.0F;
    this.projectionRenderer = new TemporalDragonProjectionRenderer(context);
  }

  @Override
  public void render(
      OrbitingMirrorImageItemDisplayEntity projection,
      float entityYaw,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight) {
    Player owner = projection.ownerUuid().map(projection.level()::getPlayerByUUID).orElse(null);
    if (owner == null
        || !owner.isAlive()
        || owner.isRemoved()
        || !DragonStateProvider.isDragon(owner)) {
      return;
    }

    float horizontalYaw = owner.getViewYRot(partialTick);
    this.projectionRenderer.render(
        owner,
        horizontalYaw,
        partialTick,
        poseStack,
        bufferSource,
        packedLight,
        PROJECTION_SCALE,
        projection.highEntropy() ? HIGH_ENTROPY_COLOR : LOW_ENTROPY_COLOR);
  }

  @Override
  public @NotNull ResourceLocation getTextureLocation(
      @NotNull OrbitingMirrorImageItemDisplayEntity entity) {
    return InventoryMenu.BLOCK_ATLAS;
  }
}
