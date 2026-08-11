package by.sapphirus.entropy_ice_dragon.mixin;

import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Removes entity targeting and pushing without breaking a player's collision with blocks. */
@Mixin(LivingEntity.class)
public abstract class ExileLivingEntityCollisionMixin {
  @Inject(method = "isPickable()Z", at = @At("HEAD"), cancellable = true, require = 1)
  private void entropyIceDragon$hideExiledHitbox(CallbackInfoReturnable<Boolean> callbackInfo) {
    LivingEntity self = (LivingEntity) (Object) this;
    if (ExileService.isExiled(self)) {
      callbackInfo.setReturnValue(false);
    }
  }

  @Inject(method = "isPushable()Z", at = @At("HEAD"), cancellable = true, require = 1)
  private void entropyIceDragon$disableExiledPushing(CallbackInfoReturnable<Boolean> callbackInfo) {
    LivingEntity self = (LivingEntity) (Object) this;
    if (ExileService.isExiled(self)) {
      callbackInfo.setReturnValue(false);
    }
  }
}
