package by.sapphirus.entropy_ice_dragon.mixin;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blocks Dragon Survival 2.0.51's unified active-ability cast entry while exiled. */
@Mixin(value = MagicData.class, remap = false)
public abstract class ExileDragonAbilityMixin {
  @Inject(
      method = "attemptCast(Lnet/minecraft/world/entity/player/Player;I)Z",
      at = @At("HEAD"),
      cancellable = true,
      require = 1,
      remap = false)
  private void entropyIceDragon$blockExiledCast(
      Player player, int slot, CallbackInfoReturnable<Boolean> callbackInfo) {
    if (DragonStateProvider.isDragon(player) && ExileService.isExiled(player)) {
      callbackInfo.setReturnValue(false);
    }
  }
}
