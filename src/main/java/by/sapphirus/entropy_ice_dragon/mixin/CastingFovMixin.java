package by.sapphirus.entropy_ice_dragon.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.handlers.magic.FOVHandler;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.compat.EntropyCastingSupport;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Prevents the virtual charging-tick advance from jumping the client's FOV animation. */
@Mixin(value = FOVHandler.class, remap = false)
public abstract class CastingFovMixin {
  @ModifyExpressionValue(
      method =
          "onFovEvent(Lnet/neoforged/neoforge/client/event/ComputeFovModifierEvent;)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lby/dragonsurvivalteam/dragonsurvival/registry/dragon/ability/DragonAbilityInstance;getCurrentTick()I"),
      require = 2,
      remap = false)
  private static int entropyIceDragon$displayCurrentTick(
      int originalTick, ComputeFovModifierEvent event) {
    DragonAbilityInstance instance =
        MagicData.getData(event.getPlayer()).getCurrentlyCasting();
    return instance == null
        ? originalTick
        : EntropyCastingSupport.state(instance).entropyIceDragon$displayCurrentTick(originalTick);
  }

  @ModifyExpressionValue(
      method =
          "onFovEvent(Lnet/neoforged/neoforge/client/event/ComputeFovModifierEvent;)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lby/dragonsurvivalteam/dragonsurvival/registry/dragon/ability/activation/Activation;getCastTime(I)I"),
      require = 1,
      remap = false)
  private static int entropyIceDragon$displayCastTime(
      int originalCastTime, ComputeFovModifierEvent event) {
    DragonAbilityInstance instance =
        MagicData.getData(event.getPlayer()).getCurrentlyCasting();
    return instance == null
        ? originalCastTime
        : EntropyCastingSupport.state(instance).entropyIceDragon$displayCastTime(originalCastTime);
  }
}
