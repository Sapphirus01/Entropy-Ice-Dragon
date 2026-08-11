package by.sapphirus.entropy_ice_dragon.mixin;

import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Suppresses vanilla entity-originated sounds while the living entity is exiled. */
@Mixin(Entity.class)
public abstract class ExileEntitySoundMixin {
  @Inject(
      method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V",
      at = @At("HEAD"),
      cancellable = true,
      require = 1)
  private void entropyIceDragon$suppressExiledSound(
      SoundEvent sound, float volume, float pitch, CallbackInfo callbackInfo) {
    Object self = this;
    if (self instanceof LivingEntity livingEntity && ExileService.isExiled(livingEntity)) {
      callbackInfo.cancel();
    }
  }
}
