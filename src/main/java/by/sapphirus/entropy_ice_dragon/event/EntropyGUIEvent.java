package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.client.gui.hud.EntropyHud;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public class EntropyGUIEvent {

  @SubscribeEvent
  public static void onRenderGui(RenderGuiEvent.Post event) {
    // 在玩家生命值条渲染后渲染我们的HUD
    EntropyHud.render(event.getGuiGraphics());
  }
}
