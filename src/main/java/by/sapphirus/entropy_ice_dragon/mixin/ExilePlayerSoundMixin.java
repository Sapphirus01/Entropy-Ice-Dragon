package by.sapphirus.entropy_ice_dragon.mixin;

import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Covers Player's override of Entity.playSound, which bypasses Entity's implementation. */
@Mixin(Player.class)
public abstract class ExilePlayerSoundMixin {
  @Inject(
      method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V",
      at = @At("HEAD"),
      cancellable = true,
      require = 1)
  private void entropyIceDragon$suppressExiledPlayerSound(
      SoundEvent sound, float volume, float pitch, CallbackInfo callbackInfo) {
    LivingEntity self = (LivingEntity) (Object) this;
    if (ExileService.isExiled(self)) {
      callbackInfo.cancel();
    }
  }
}
