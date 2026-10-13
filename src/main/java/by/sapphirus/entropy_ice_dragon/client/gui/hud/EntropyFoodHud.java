package by.sapphirus.entropy_ice_dragon.client.gui.hud;

import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Compact owner-only meal and transition rows, sharing the entropy bars' footprint. */
public final class EntropyFoodHud {
  private EntropyFoodHud() {}

  public static int render(GuiGraphics graphics, LocalPlayer player, int right, int width, int height) {
    int used = 0;
    double entropy = EntropyFoodService.remainingEntropy(player);
    float mana = EntropyFoodService.remainingMana(player);
    float stored = EntropyFoodService.storedMana(player);
    if (Math.abs(entropy) >= 0.05 || mana >= 0.05 || stored > 0.0F) {
      used += row(graphics, Component.translatable("hud.entropy_ice_dragon.food",
          String.format(Locale.ROOT, "%+.1f", entropy), number(mana), number(stored)),
          right, width, height + used, 0xFFD6EDFF);
    }
    int lockTicks = EntropyFoodService.breathLockTicks(player);
    if (lockTicks > 0) {
      double phaseEntropy = EntropyFoodService.breathEntropy(player, 0.0);
      String phase = phaseEntropy < 8.0 ? "low" : phaseEntropy < 14.0 ? "medium" : "high";
      used += row(graphics, Component.translatable("hud.entropy_ice_dragon.breath_lock",
          Component.translatable("hud.entropy_ice_dragon.phase." + phase), number(lockTicks / 20.0)),
          right, width, height + used, 0xFFD8C5FF);
    }
    var pulse = player.getEffect(EIDEffects.CHAOS_PULSE_EFFECT);
    var echo = player.getEffect(EIDEffects.ORDER_ECHO_EFFECT);
    if (pulse != null || echo != null) {
      var effect = pulse != null ? pulse : echo;
      used += row(graphics, Component.translatable("hud.entropy_ice_dragon.transition",
          Component.translatable(pulse != null ? "effect.entropy_ice_dragon.chaos_pulse"
              : "effect.entropy_ice_dragon.order_echo"), number(effect.getDuration() / 20.0)),
          right, width, height + used, pulse != null ? 0xFFD38AFF : 0xFF9EDFFF);
    }
    return used;
  }

  private static int row(GuiGraphics graphics, Component text, int right, int width, int height, int color) {
    var minecraft = Minecraft.getInstance();
    int textWidth = minecraft.font.width(text);
    float scale = Math.min(1.0F, (float) width / Math.max(1, textWidth));
    graphics.pose().pushPose();
    graphics.pose().translate(right - textWidth * scale,
        minecraft.getWindow().getGuiScaledHeight() - height, 0.0F);
    graphics.pose().scale(scale, scale, 1.0F);
    graphics.drawString(minecraft.font, text, 0, 0, color, true);
    graphics.pose().popPose();
    return minecraft.font.lineHeight + 2;
  }

  private static String number(double number) {
    return String.format(Locale.ROOT, "%.1f", number);
  }
}
