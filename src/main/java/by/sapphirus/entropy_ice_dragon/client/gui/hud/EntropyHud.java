package by.sapphirus.entropy_ice_dragon.client.gui.hud;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/** 自定义龙种属性条HUD */
public class EntropyHud {
  private static final int ICON_SIZE = 9;
  private static final int ICON_SPACING = 8;
  private static final int ICON_COUNT = 10;
  private static final int FULL_FRAME_U = 0;
  private static final int LEGACY_HALF_FRAME_U = 9;
  private static final int HALF_FILLED_WIDTH = 5;
  private static final int EMPTY_FRAME_U = 18;
  private static final int TEXTURE_WIDTH = 27;
  private static final int TEXTURE_HEIGHT = 9;

  // 属性类型常量
  public static final String MANA_TYPE = "mana";
  public static final String RAGE_TYPE = "rage";

  public static void render(@NotNull final GuiGraphics graphics) {
    if (Minecraft.getInstance().options.hideGui) {
      return;
    }

    LocalPlayer player = Minecraft.getInstance().player;
    if (player == null) {
      return;
    }

    // 判断是否是你要的龙种
    if (!DragonStateProvider.isDragon(player)) {
      return;
    }
    if (PlayerUtil.playerIsNotEntropyIceDragon(player)) {
      return;
    }

    double entropy = getEntropyValue(player);
    int rightHeight = Minecraft.getInstance().gui.rightHeight;
    if (entropy >= 0) {
      renderEntropyBar(
          graphics,
          entropy,
          Entropy_ice_dragon.addonId("textures/gui/custom/entropy.png"),
          rightHeight);
      rightHeight += 10;
    }

    // 更新原版HUD高度偏移
    Minecraft.getInstance().gui.rightHeight = rightHeight;
  }

  private static void renderLikeHungerBar(
      GuiGraphics graphics, double value, ResourceLocation texture, int rightHeight) {
    int foodLevel = Mth.ceil(value * 20); // 转换为0-20级

    int left = Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2 + 91;
    int top = Minecraft.getInstance().getWindow().getGuiScaledHeight() - rightHeight;

    for (int i = 0; i < ICON_COUNT; ++i) {
      // 抖动效果：低值时抖动
      int offset = 0;
      if (value < 0.3f && Minecraft.getInstance().player.tickCount % 10 < 5) {
        offset = Minecraft.getInstance().player.level().random.nextInt(3) - 1;
      }

      int uOffset;
      if (i * 2 + 1 < foodLevel) {
        uOffset = FULL_FRAME_U; // 满
      } else if (i * 2 + 1 == foodLevel) {
        uOffset = LEGACY_HALF_FRAME_U; // 半满
      } else {
        uOffset = EMPTY_FRAME_U; // 空
      }

      graphics.blit(
          texture,
          left - i * ICON_SPACING - ICON_SIZE,
          top + offset,
          ICON_SIZE,
          ICON_SIZE,
          uOffset,
          0,
          ICON_SIZE,
          ICON_SIZE,
          TEXTURE_WIDTH,
          TEXTURE_HEIGHT);
    }
  }

  private static void renderEntropyBar(
      GuiGraphics graphics, double entropy, ResourceLocation texture, int rightHeight) {
    // 计算图标位置（屏幕右侧，类似饥饿条位置）
    int left = Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2 + 91;
    int top = Minecraft.getInstance().getWindow().getGuiScaledHeight() - rightHeight;

    // 将熵值四舍五入到最近的整数
    int entropyLevel = (int) Math.round(entropy);

    // 渲染10个图标，每个图标代表2熵值
    for (int i = 0; i < ICON_COUNT; ++i) {
      int visualSlot = ICON_COUNT - 1 - i;
      // 计算当前图标代表的熵值范围
      int minEntropyForFull = (i * 2) + 2; // 需要这个值才能显示满图标
      int halfEntropy = (i * 2) + 1; // 显示半满图标的熵值

      // 抖动效果：熵值低于4时抖动
      int offset = 0;
      if (entropyLevel < 4 && Minecraft.getInstance().player.tickCount % 10 < 5) {
        offset = Minecraft.getInstance().player.level().random.nextInt(3) - 1;
      }

      int x = left - visualSlot * ICON_SPACING - ICON_SIZE;
      int y = top + offset;
      if (entropyLevel >= minEntropyForFull) {
        blitIconFrame(graphics, texture, x, y, FULL_FRAME_U);
      } else if (entropyLevel == halfEntropy) {
        // 先保留完整空轮廓，再仅用完整帧左侧覆盖填充区域。
        blitIconFrame(graphics, texture, x, y, EMPTY_FRAME_U);
        graphics.blit(
            texture,
            x,
            y,
            HALF_FILLED_WIDTH,
            ICON_SIZE,
            FULL_FRAME_U,
            0,
            HALF_FILLED_WIDTH,
            ICON_SIZE,
            TEXTURE_WIDTH,
            TEXTURE_HEIGHT);
      } else {
        blitIconFrame(graphics, texture, x, y, EMPTY_FRAME_U);
      }
    }
  }

  private static void blitIconFrame(
      GuiGraphics graphics, ResourceLocation texture, int x, int y, int uOffset) {
    graphics.blit(
        texture,
        x,
        y,
        ICON_SIZE,
        ICON_SIZE,
        uOffset,
        0,
        ICON_SIZE,
        ICON_SIZE,
        TEXTURE_WIDTH,
        TEXTURE_HEIGHT);
  }

  // === 你需要自己实现的部分 ===

  // private static boolean isYourCustomDragon(LocalPlayer player) {
  //    // 这里实现你的龙种判断逻辑
  //    // 示例：检查玩家NBT标签或能力
  //    return player.getPersistentData().getBoolean("is_custom_dragon");
  // }

  private static float getManaValue(LocalPlayer player) {
    // 从玩家数据获取魔力值（0.0-1.0）
    return player.getPersistentData().getFloat("custom_mana") / 100f;
  }

  private static float getRageValue(LocalPlayer player) {
    // 从玩家数据获取怒气值（0.0-1.0）
    return player.getPersistentData().getFloat("custom_rage") / 100f;
  }

  private static double getEntropyValue(LocalPlayer player) {
    // 从玩家数据获取怒气值（0.0-1.0）
    return EntropyAttachmentHandler.getEntropy(player);
  }
}
