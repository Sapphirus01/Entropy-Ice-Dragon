package by.sapphirus.entropy_ice_dragon.entity.client;

import by.dragonsurvivalteam.dragonsurvival.common.entity.DragonEntity;
import by.dragonsurvivalteam.dragonsurvival.registry.DSEntities;
import by.dragonsurvivalteam.dragonsurvival.util.DragonAnimations;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyAreaDragonProjectionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.Color;

/** Renders a fading copy of the reduction-area caster's current dragon model. */
public final class EntropyAreaDragonProjectionRenderer
    extends EntityRenderer<EntropyAreaDragonProjectionEntity> {
  private static final float MODEL_FORWARD_AXIS_CORRECTION_DEGREES = -90.0F;
  private final TemporalDragonProjectionRenderer projectionRenderer;
  private final Map<EntropyAreaDragonProjectionEntity, CachedAttackDragon> attackDragons =
      new WeakHashMap<>();

  public EntropyAreaDragonProjectionRenderer(EntityRendererProvider.Context context) {
    super(context);
    this.shadowRadius = 0.0F;
    this.projectionRenderer = new TemporalDragonProjectionRenderer(context);
  }

  @Override
  public void render(
      EntropyAreaDragonProjectionEntity projection,
      float entityYaw,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight) {
    Player owner = projection.ownerUuid().map(projection.level()::getPlayerByUUID).orElse(null);
    if (owner == null || !owner.isAlive() || owner.isRemoved()) {
      return;
    }

    float progress =
        Math.clamp(
            (projection.lifeTicks() + partialTick)
                / EntropyAreaDragonProjectionEntity.DIVE_DURATION_TICKS,
            0.0F,
            1.0F);
    float fadeIn = smoothstep(Math.clamp(progress / 0.12F, 0.0F, 1.0F));
    float fadeOut = 1.0F - smoothstep(Math.clamp((progress - 0.80F) / 0.20F, 0.0F, 1.0F));
    float visibility = Math.min(fadeIn, fadeOut);
    int alpha = Math.max(0, Math.round(126.0F * visibility));
    if (alpha <= 0) {
      return;
    }
    CachedAttackDragon cachedDragon = attackDragon(projection, owner);
    cachedDragon.dragon().tickCount = projection.lifeTicks();
    Color color =
        switch (projection.entropyBand()) {
          case LOW -> Color.ofRGBA(116, 220, 255, alpha);
          case NORMAL -> Color.ofRGBA(72, 132, 246, alpha);
          case HIGH -> Color.ofRGBA(142, 76, 236, alpha);
        };
    poseStack.pushPose();
    try {
      float diveYaw = Mth.rotLerp(partialTick, projection.yRotO, projection.getYRot());
      float divePitch = Mth.rotLerp(partialTick, projection.xRotO, projection.getXRot());
      // The temporal renderer negates Minecraft pitch. Using -90 here applies +90 around local X:
      // exactly a 180-degree flip from the previous tail-first correction.
      float correctedDivePitch = divePitch + MODEL_FORWARD_AXIS_CORRECTION_DEGREES;
      this.projectionRenderer.render(
          owner,
          cachedDragon.dragon(),
          diveYaw,
          correctedDivePitch,
          partialTick,
          poseStack,
          bufferSource,
          packedLight,
          0.364F + Mth.sin(progress * (float) Math.PI) * 0.035F,
          color);
    } finally {
      poseStack.popPose();
    }
  }

  @Override
  public @NotNull ResourceLocation getTextureLocation(
      @NotNull EntropyAreaDragonProjectionEntity entity) {
    return InventoryMenu.BLOCK_ATLAS;
  }

  private static float smoothstep(float value) {
    float clamped = Math.clamp(value, 0.0F, 1.0F);
    return clamped * clamped * (3.0F - 2.0F * clamped);
  }

  private CachedAttackDragon attackDragon(
      EntropyAreaDragonProjectionEntity projection, Player owner) {
    int animationIndex = projection.attackAnimationIndex();
    CachedAttackDragon cached = this.attackDragons.get(projection);
    if (cached == null
        || cached.animationIndex() != animationIndex
        || cached.dragon().playerId == null
        || cached.dragon().playerId.intValue() != owner.getId()) {
      cached =
          new CachedAttackDragon(animationIndex, new AttackProjectionDragon(owner, animationIndex));
      this.attackDragons.put(projection, cached);
    }
    return cached;
  }

  private static RawAnimation attackAnimation(int animationIndex) {
    return switch (Math.clamp(animationIndex, 0, 1)) {
      case 0 -> DragonAnimations.FLY_DIVE.getAnimation();
      default -> DragonAnimations.FLY_DIVE_ALT.getAnimation();
    };
  }

  private record CachedAttackDragon(int animationIndex, AttackProjectionDragon dragon) {}

  /**
   * One independent GeckoLib controller per projection prevents animations resetting each other.
   */
  private static final class AttackProjectionDragon extends DragonEntity {
    private final RawAnimation attackAnimation;

    private AttackProjectionDragon(Player owner, int animationIndex) {
      super(DSEntities.DRAGON.get(), owner.level());
      this.playerId = owner.getId();
      this.attackAnimation = attackAnimation(animationIndex);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar registrar) {
      this.mainAnimationController =
          new AnimationController<>(
              this, "main", 4, state -> state.setAndContinue(this.attackAnimation));
      registrar.add(this.mainAnimationController);
    }
  }
}
