package by.sapphirus.entropy_ice_dragon.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.gui.screens.DragonSkinsScreen;
import by.dragonsurvivalteam.dragonsurvival.client.gui.screens.dragon_editor.buttons.DragonBodyButton;
import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.data_maps.BodyIcons;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.DragonBody;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies the species body icon map in the skins menu, which upstream otherwise bypasses. */
@Mixin(value = DragonBodyButton.class, remap = false)
public abstract class DragonBodyIconMixin {
  @Shadow @Final @Mutable private ResourceLocation icon;

  @Inject(
      method =
          "<init>(Lnet/minecraft/client/gui/screens/Screen;IIIILnet/minecraft/core/Holder;Lnet/minecraft/resources/ResourceLocation;Lby/dragonsurvivalteam/dragonsurvival/client/gui/screens/dragon_editor/buttons/DragonBodyButton$LockedReason;Lnet/minecraft/client/gui/components/Button$OnPress;ZZ)V",
      at = @At("TAIL"),
      require = 1,
      remap = false)
  private void entropyIceDragon$useSpeciesBodyIcon(
      Screen screen,
      int x,
      int y,
      int width,
      int height,
      Holder<DragonBody> dragonBody,
      ResourceLocation location,
      DragonBodyButton.LockedReason locked,
      Button.OnPress action,
      boolean useBackground,
      boolean noTooltip,
      CallbackInfo callback) {
    if (!(screen instanceof DragonSkinsScreen)) {
      return;
    }
    var player = Minecraft.getInstance().player;
    if (player == null) {
      return;
    }
    // The skin browser's preview handler became static in newer Dragon Survival versions
    // and can use a cave-dragon fallback for addon species. Use the owner's real species.
    var handler = DragonStateProvider.getData(player);
    if (Entropy_ice_dragon.dragonSurvivalId("entropy_ice_dragon").equals(handler.speciesId())) {
      icon = BodyIcons.getIcon(dragonBody, handler.speciesKey());
    }
  }
}
