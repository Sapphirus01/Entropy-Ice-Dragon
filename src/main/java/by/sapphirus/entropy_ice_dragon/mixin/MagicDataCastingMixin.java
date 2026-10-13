package by.sapphirus.entropy_ice_dragon.mixin;

import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.compat.EntropyCastingState;
import by.sapphirus.entropy_ice_dragon.compat.EntropyCastingSupport;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Captures a successful cast before DS activates the instance or starts its HUD countdown. */
@Mixin(value = MagicData.class, remap = false)
public abstract class MagicDataCastingMixin {
  @ModifyExpressionValue(
      method = "beginCasting(Lnet/minecraft/world/entity/player/Player;)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lby/dragonsurvivalteam/dragonsurvival/registry/dragon/ability/activation/Activation;getCastTime(I)I"),
      require = 1,
      remap = false)
  private int entropyIceDragon$prepareCast(int originalCastTime, Player player) {
    DragonAbilityInstance instance = ((MagicData) (Object) this).getSelectedAbility();
    if (instance == null) {
      return originalCastTime;
    }
    EntropyCastingState state = EntropyCastingSupport.state(instance);
    state.entropyIceDragon$prepareCast(player, originalCastTime);
    return state.entropyIceDragon$displayCastTime(originalCastTime);
  }
}
