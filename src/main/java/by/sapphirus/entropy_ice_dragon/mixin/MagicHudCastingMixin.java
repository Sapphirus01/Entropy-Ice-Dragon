package by.sapphirus.entropy_ice_dragon.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.gui.hud.MagicHUD;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.compat.EntropyCastingSupport;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Uses the same captured duration for the HUD's countdown and progress denominator. */
@Mixin(value = MagicHUD.class, remap = false)
public abstract class MagicHudCastingMixin {
  @ModifyExpressionValue(
      method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lby/dragonsurvivalteam/dragonsurvival/registry/dragon/ability/activation/Activation;getCastTime(I)I"),
      require = 1,
      remap = false)
  private static int entropyIceDragon$displayCastTime(int originalCastTime) {
    Player player = Minecraft.getInstance().player;
    if (player == null) {
      return originalCastTime;
    }
    DragonAbilityInstance instance = MagicData.getData(player).getCurrentlyCasting();
    return instance == null
        ? originalCastTime
        : EntropyCastingSupport.state(instance).entropyIceDragon$displayCastTime(originalCastTime);
  }
}
