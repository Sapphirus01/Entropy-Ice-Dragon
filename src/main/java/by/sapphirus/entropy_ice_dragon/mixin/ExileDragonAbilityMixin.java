package by.sapphirus.entropy_ice_dragon.mixin;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAvatarService;
import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Guards Dragon Survival 2.0.51's unified active-ability cast entry. */
@Mixin(value = MagicData.class, remap = false)
public abstract class ExileDragonAbilityMixin {
  @Inject(
      method = "attemptCast(Lnet/minecraft/world/entity/player/Player;I)Z",
      at = @At("HEAD"),
      cancellable = true,
      require = 1,
      remap = false)
  private void entropyIceDragon$guardCast(
      Player player, int slot, CallbackInfoReturnable<Boolean> callbackInfo) {
    if (!DragonStateProvider.isDragon(player)) {
      return;
    }
    if (ExileService.isExiled(player)) {
      callbackInfo.setReturnValue(false);
      return;
    }
    MagicData magicData = (MagicData) (Object) this;
    DragonAbilityInstance ability = magicData.fromSlot(slot);
    if (player.hasEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT)
        && ability != null
        && EntropyIceAvatarService.ABILITY_ID.equals(ability.location())) {
      // The control effect owns this activation until it expires; ignore duplicate avatar casts.
      callbackInfo.setReturnValue(false);
    }
  }
}
