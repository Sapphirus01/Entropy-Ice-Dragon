package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.client.gui.hud.EntropyHud;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public class EntropyGUIEvent {
  private static final ResourceLocation ENTROPY_HUD_LAYER =
      Entropy_ice_dragon.addonId("entropy_hud");

  @SubscribeEvent
  public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
    event.registerAbove(
        VanillaGuiLayers.CHAT,
        ENTROPY_HUD_LAYER,
        (graphics, partialTick) -> EntropyHud.render(graphics));
  }
}
