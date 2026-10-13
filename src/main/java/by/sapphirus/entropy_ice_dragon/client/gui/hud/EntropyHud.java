package by.sapphirus.entropy_ice_dragon.client.gui.hud;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyExperienceView;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIcePowerEffect;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import by.sapphirus.entropy_ice_dragon.service.EntropyVisualStateService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.NotNull;

/** 自定义龙种属性条HUD */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public class EntropyHud {
  private static final int ICON_SIZE = 9;
  private static final int ICON_SPACING = 8;
  private static final int ICON_COUNT = 10;
  private static final int HUD_ROW_HEIGHT = 10;
  private static final int BAR_WIDTH = (ICON_COUNT - 1) * ICON_SPACING + ICON_SIZE;
  private static final int TREND_HOLD_TICKS = 20;
  private static final int FULL_FRAME_U = 0;
  private static final int HALF_FRAME_U = 9;
  private static final int EMPTY_FRAME_U = 18;
  private static final int TEXTURE_WIDTH = 27;
  private static final int TEXTURE_HEIGHT = 9;
  private static final ResourceLocation ENTROPY_TEXTURE =
      Entropy_ice_dragon.addonId("textures/gui/custom/entropy.png");
  private static final ResourceLocation ENTROPY_ICE_TEXTURE =
      Entropy_ice_dragon.addonId("textures/gui/custom/entropy_ice.png");
  private static LocalPlayer visualPlayer;
  private static ClientLevel visualLevel;
  private static double previousEntropy;
  private static double displayedEntropy;
  private static double displayedIce;
  private static int trendDirection;
  private static int trendUntilTick;
  private static long lastFrameNanos;

  // 属性类型常量
  public static final String MANA_TYPE = "mana";
  public static final String RAGE_TYPE = "rage";

  public static void render(@NotNull final GuiGraphics graphics) {
    Minecraft minecraft = Minecraft.getInstance();
    LocalPlayer player = minecraft.player;
    if (!canShowHud(player)) {
      clearVisualState();
      return;
    }
    if (minecraft.options.hideGui) {
      return;
    }

    double entropy = getEntropyValue(player);
    int entropyIceStacks = Mth.clamp(EntropyIceStackService.getStacks(player), 0, ICON_COUNT * 2);
    sampleVisualState(player, entropy, entropyIceStacks);
    interpolateBars(entropy, entropyIceStacks);
    double coreThreshold = EntropyVisualStateService.coreThreshold(player);
    boolean overCore = entropy > coreThreshold;
    int rightHeight = minecraft.gui.rightHeight;
    renderBar(graphics, player, displayedEntropy, ENTROPY_TEXTURE, rightHeight, overCore);
    renderCoreThreshold(graphics, coreThreshold, rightHeight, overCore);
    rightHeight += HUD_ROW_HEIGHT;
    renderBar(graphics, player, displayedIce, ENTROPY_ICE_TEXTURE, rightHeight, false);
    renderRowLabel(
        graphics,
        Component.translatable(
            "hud.entropy_ice_dragon.resources",
            formatValue(entropy),
            trendComponent(player),
            entropyIceStacks),
        rightHeight,
        overCore ? 0xFFD38AFF : 0xFF9EDFFF);
    rightHeight += HUD_ROW_HEIGHT + minecraft.font.lineHeight + 2;
    rightHeight += renderExperienceStatus(graphics, player, entropy, overCore, rightHeight);
    rightHeight += EntropyFoodHud.render(graphics, player, barRight(), BAR_WIDTH, rightHeight);

    // 更新原版HUD高度偏移
    minecraft.gui.rightHeight = rightHeight;
  }

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    LocalPlayer player = minecraft.player;
    // The object identity, including the level, matters even when a reconnect keeps the same UUID.
    if (!canShowHud(player)) {
      clearVisualState();
    } else {
      sampleVisualState(player, getEntropyValue(player), EntropyIceStackService.getStacks(player));
    }
  }

  private static boolean canShowHud(LocalPlayer player) {
    return player != null
        && Minecraft.getInstance().level != null
        && DragonStateProvider.isDragon(player)
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  private static void sampleVisualState(LocalPlayer player, double entropy, int iceStacks) {
    ClientLevel level = Minecraft.getInstance().level;
    if (visualPlayer != player || visualLevel != level) {
      clearVisualState();
      visualPlayer = player;
      visualLevel = level;
      previousEntropy = entropy;
      displayedEntropy = entropy;
      displayedIce = iceStacks;
    }
    double change = entropy - previousEntropy;
    if (Math.abs(change) > 1.0E-4) {
      trendDirection = change > 0.0 ? 1 : -1;
      trendUntilTick = player.tickCount + TREND_HOLD_TICKS;
    }
    previousEntropy = entropy;
  }

  private static void interpolateBars(double entropy, int iceStacks) {
    long frameNanos = System.nanoTime();
    double elapsedSeconds =
        lastFrameNanos == 0L ? 0.0 : Math.clamp((frameNanos - lastFrameNanos) / 1.0E9, 0.0, 0.25);
    lastFrameNanos = frameNanos;
    double blend = 1.0 - Math.exp(-12.0 * elapsedSeconds);
    displayedEntropy += (entropy - displayedEntropy) * blend;
    displayedIce += (iceStacks - displayedIce) * blend;
  }

  private static void clearVisualState() {
    visualPlayer = null;
    visualLevel = null;
    previousEntropy = 0.0;
    displayedEntropy = 0.0;
    displayedIce = 0.0;
    trendDirection = 0;
    trendUntilTick = 0;
    lastFrameNanos = 0L;
  }

  private static Component trendComponent(LocalPlayer player) {
    String trend =
        player.tickCount >= trendUntilTick || trendDirection == 0
            ? "steady"
            : trendDirection > 0 ? "rising" : "falling";
    return Component.translatable("hud.entropy_ice_dragon.trend." + trend);
  }

  private static String formatValue(double value) {
    return String.format(Locale.ROOT, "%.1f", value);
  }

  private static int barRight() {
    int width = Minecraft.getInstance().getWindow().getGuiScaledWidth();
    return Math.max(BAR_WIDTH + 2, Math.min(width - 2, width / 2 + 91));
  }

  private static void renderCoreThreshold(
      GuiGraphics graphics, double threshold, int rightHeight, boolean overCore) {
    int right = barRight();
    int top = Minecraft.getInstance().getWindow().getGuiScaledHeight() - rightHeight;
    int markerX = right - 1 - Mth.floor(threshold / 20.0 * (BAR_WIDTH - 1));
    graphics.fill(markerX, top - 1, markerX + 1, top + ICON_SIZE + 1, 0xFFE1C284);
    if (overCore) {
      graphics.fill(right - BAR_WIDTH, top + ICON_SIZE, right, top + ICON_SIZE + 1, 0xFFB47DEC);
    }
  }

  private static void renderRowLabel(
      GuiGraphics graphics, Component label, int rightHeight, int color) {
    Minecraft minecraft = Minecraft.getInstance();
    int top = minecraft.getWindow().getGuiScaledHeight() - rightHeight;
    renderFittedText(graphics, label, top - minecraft.font.lineHeight - 2, color);
  }

  private static int renderExperienceStatus(
      GuiGraphics graphics,
      LocalPlayer player,
      double entropy,
      boolean overCore,
      int rightHeight) {
    EntropyExperienceView view = player.getData(EIDAttachments.ENTROPY_EXPERIENCE_VIEW);
    boolean coreActive = player.hasEffect(EIDEffects.ENTROPY_CHANGE_EFFECT);
    Component status;
    int color;
    var stability = player.getEffect(EIDEffects.CORE_STABILITY_EFFECT);
    if (coreActive && stability != null) {
      status =
          Component.translatable(
              "hud.entropy_ice_dragon.core.stable", Math.max(0, (stability.getDuration() + 19) / 20));
      color = 0xFF9EDFFF;
    } else if (coreActive && overCore && view.coreGraceTicks() < 60) {
      status =
          Component.translatable(
              "hud.entropy_ice_dragon.core.strain", formatValue((60 - view.coreGraceTicks()) / 20.0));
      color = 0xFFE1C284;
    } else if (coreActive && (overCore || view.corePressure() > 0.0)) {
      status =
          Component.translatable(
              overCore
                  ? "hud.entropy_ice_dragon.core.erosion"
                  : "hud.entropy_ice_dragon.core.recovering",
              Math.round(view.corePressure() * 100.0));
      color = overCore ? 0xFFD38AFF : 0xFF9EDFFF;
    } else if (player.hasEffect(EIDEffects.ENTROPY_ICE_POWER_EFFECT)
        && (view.crystallizationTicks() > 0
            || entropy < EntropyIcePowerEffect.STACK_ENTROPY_THRESHOLD)) {
      boolean accumulating =
          entropy < EntropyIcePowerEffect.STACK_ENTROPY_THRESHOLD
              && EntropyIceStackService.getStacks(player) < EntropyIceStackService.getMaximumStacks();
      status =
          Component.translatable(
              accumulating
                  ? "hud.entropy_ice_dragon.crystallizing"
                  : "hud.entropy_ice_dragon.crystallizing_paused",
              view.crystallizationTicks() * 100 / 400);
      color = 0xFFC5F3FF;
    } else {
      return 0;
    }
    Minecraft minecraft = Minecraft.getInstance();
    renderFittedText(
        graphics, status, minecraft.getWindow().getGuiScaledHeight() - rightHeight, color);
    return minecraft.font.lineHeight + 2;
  }

  private static void renderFittedText(
      GuiGraphics graphics, Component label, int top, int color) {
    Minecraft minecraft = Minecraft.getInstance();
    int labelWidth = minecraft.font.width(label);
    float scale = Math.min(1.0F, (float) BAR_WIDTH / Math.max(1, labelWidth));
    // Translations share the bars' footprint instead of competing with the left-hand HUD.
    graphics.pose().pushPose();
    graphics.pose().translate(barRight() - labelWidth * scale, top, 0.0F);
    graphics.pose().scale(scale, scale, 1.0F);
    graphics.drawString(minecraft.font, label, 0, 0, color, true);
    graphics.pose().popPose();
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
        uOffset = HALF_FRAME_U; // 半满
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

  private static void renderBar(
      GuiGraphics graphics,
      LocalPlayer player,
      double level,
      ResourceLocation texture,
      int rightHeight,
      boolean shake) {
    // 计算图标位置（屏幕右侧，类似饥饿条位置）
    int left = barRight();
    int top = Minecraft.getInstance().getWindow().getGuiScaledHeight() - rightHeight;

    // 渲染10个图标，每个图标代表2熵值
    for (int i = 0; i < ICON_COUNT; ++i) {
      // The warning uses real entropy, while only icon fill is interpolated.
      int offset = 0;
      if (shake && player.tickCount % 10 < 5) {
        offset = (player.tickCount + i) % 3 - 1;
      }

      int x = left - i * ICON_SPACING - ICON_SIZE;
      int y = top + offset;
      blitIconFrame(graphics, texture, x, y, EMPTY_FRAME_U);
      int fillWidth =
          (int) Math.round(Mth.clamp((level - i * 2.0) / 2.0, 0.0, 1.0) * ICON_SIZE);
      if (fillWidth > 0) {
        int start = ICON_SIZE - fillWidth;
        graphics.blit(
            texture,
            x + start,
            y,
            fillWidth,
            ICON_SIZE,
            FULL_FRAME_U + start,
            0,
            fillWidth,
            ICON_SIZE,
            TEXTURE_WIDTH,
            TEXTURE_HEIGHT);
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
