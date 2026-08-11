package by.sapphirus.entropy_ice_dragon.mixin;

import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Hides the fire pass rendered outside LivingEntityRenderer. */
@Mixin(EntityRenderDispatcher.class)
public abstract class ExileEntityRenderDispatcherMixin {
  @Redirect(
      method =
          "render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/world/entity/Entity;displayFireAnimation()Z"),
      require = 1)
  private boolean entropyIceDragon$hideExiledFire(Entity entity) {
    return (!(entity instanceof LivingEntity livingEntity) || !ExileService.isExiled(livingEntity))
        && entity.displayFireAnimation();
  }
}
