package by.sapphirus.entropy_ice_dragon.client.gui.hud;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;

/** Places owner status rows around the actual boss bars and vanilla effect-icon rows. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyStatusLayout {
  private static int bossBottom;
  private static int bossLeft = Integer.MAX_VALUE;
  private static int bossRight;

  private final GuiGraphics graphics;
  private final Minecraft minecraft;
  private final int guiWidth;
  private final int guiHeight;
  private final int rowStep;
  private final int upperLimit;
  private final int effectBottom;
  private final int rightTop;
  private final int leftTop;
  private int column;
  private int nextY;

  EntropyStatusLayout(GuiGraphics graphics, LocalPlayer player) {
    this.graphics = graphics;
    minecraft = Minecraft.getInstance();
    guiWidth = graphics.guiWidth();
    guiHeight = graphics.guiHeight();
    rowStep = minecraft.font.lineHeight + 1;
    // Actionbar text is centered near H-68; chat and the hotbar occupy the lower corners.
    upperLimit = guiHeight - 82;
    effectBottom = effectIconBottom(player);
    // A long row of effect icons can extend across the center into the left column, too.
    leftTop = Math.max(effectBottom, Math.max(4, bossBottom + 4));
    rightTop = leftTop;
    nextY = rightTop;
  }

  @SubscribeEvent
  public static void onRenderGui(RenderGuiEvent.Pre event) {
    bossBottom = 0;
    bossLeft = Integer.MAX_VALUE;
    bossRight = 0;
  }

  @SubscribeEvent
  public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
    bossBottom = Math.max(bossBottom, event.getY() + Math.max(9, event.getIncrement()));
    int titleWidth = Minecraft.getInstance().font.width(event.getBossEvent().getName());
    int titleLeft = event.getGuiGraphics().guiWidth() / 2 - titleWidth / 2;
    bossLeft = Math.min(bossLeft, Math.min(event.getX(), titleLeft));
    bossRight = Math.max(bossRight, Math.max(event.getX() + 182, titleLeft + titleWidth));
  }

  void row(Component text, int color) {
    if (minecraft.screen instanceof ChatScreen) {
      return;
    }
    while (nextY + minecraft.font.lineHeight > limit() && column < 3) {
      column++;
      nextY =
          switch (column) {
            case 1 -> leftTop;
            case 2 -> effectBottom;
            default -> effectBottom;
          };
    }
    if (nextY + minecraft.font.lineHeight > limit()) {
      return;
    }
    int right = column == 3 ? bossLeft - 4 : column == 1 ? guiWidth / 2 - 4 : guiWidth - 4;
    int width =
        column == 2
            ? guiWidth - bossRight - 8
            : column == 3 ? bossLeft - 8 : Math.max(36, guiWidth / 2 - 8);
    draw(text, color, right, width, nextY);
    nextY += rowStep;
  }

  private int limit() {
    return switch (column) {
      case 0, 1 -> upperLimit;
      case 2 -> guiWidth - bossRight - 8 >= 28 ? Math.min(upperLimit, bossBottom) : 0;
      case 3 -> bossLeft - 8 >= 28 ? Math.min(upperLimit, bossBottom) : 0;
      default -> 0;
    };
  }

  private void draw(Component text, int color, int right, int width, int top) {
    int textWidth = minecraft.font.width(text);
    float scale = Math.min(1.0F, (float) width / Math.max(1, textWidth));
    graphics.pose().pushPose();
    graphics.pose().translate(right - textWidth * scale, top, 0.0F);
    graphics.pose().scale(scale, scale, 1.0F);
    graphics.drawString(minecraft.font, text, 0, 0, color, true);
    graphics.pose().popPose();
  }

  private int effectIconBottom(LocalPlayer player) {
    boolean positive = false;
    boolean negative = false;
    for (var effect : player.getActiveEffects()) {
      if (!effect.showIcon() || !IClientMobEffectExtensions.of(effect).isVisibleInGui(effect)) {
        continue;
      }
      if (effect.getEffect().value().isBeneficial()) {
        positive = true;
      } else {
        negative = true;
      }
    }
    int demoOffset = minecraft.isDemo() ? 15 : 0;
    return negative ? 55 + demoOffset : positive ? 29 + demoOffset : 4;
  }
}
