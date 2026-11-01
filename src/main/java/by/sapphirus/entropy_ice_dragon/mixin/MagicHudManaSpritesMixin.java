package by.sapphirus.entropy_ice_dragon.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.gui.hud.MagicHUD;
import by.dragonsurvivalteam.dragonsurvival.common.codecs.MiscResources;
import by.sapphirus.entropy_ice_dragon.client.gui.hud.EntropyManaSprites;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps Dragon Survival's rendering topology and substitutes only this species' artwork. */
@Mixin(value = MagicHUD.class, remap = false)
public abstract class MagicHudManaSpritesMixin {
  @ModifyExpressionValue(
      method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lby/dragonsurvivalteam/dragonsurvival/common/codecs/MiscResources;manaSprites()Ljava/util/Optional;"),
      require = 1,
      remap = false)
  private static Optional<MiscResources.ManaSprites> entropyIceDragon$phaseManaSprites(
      Optional<MiscResources.ManaSprites> original) {
    return EntropyManaSprites.forPlayer(Minecraft.getInstance().player, original);
  }
}
