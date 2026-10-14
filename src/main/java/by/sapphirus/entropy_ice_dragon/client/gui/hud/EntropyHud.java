package by.sapphirus.entropy_ice_dragon.client.gui.hud;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyExperienceView;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyIcePowerEffect;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAvatarService;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import by.sapphirus.entropy_ice_dragon.service.EntropyVisualStateService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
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
    ActionPreview preview = actionPreview(player, entropy);
    int rightHeight = minecraft.gui.rightHeight;
    renderBar(graphics, player, displayedEntropy, ENTROPY_TEXTURE, rightHeight, overCore, preview);
    renderCoreThreshold(graphics, coreThreshold, rightHeight, overCore);
    rightHeight += HUD_ROW_HEIGHT;
    renderBar(graphics, player, displayedIce, ENTROPY_ICE_TEXTURE, rightHeight, false, null);
    rightHeight += HUD_ROW_HEIGHT;
    EntropyStatusLayout status = new EntropyStatusLayout(graphics, player);
    status.row(
        Component.translatable(
            "hud.entropy_ice_dragon.resources",
            formatValue(entropy),
            trendComponent(player),
            entropyIceStacks),
        overCore ? 0xFFD38AFF : 0xFF9EDFFF);
    if (preview != null) {
      status.row(preview.text(), preview.color());
    }
    renderExperienceStatus(status, player, entropy, overCore);
    renderAvatarDebt(status, player);
    EntropyFoodHud.render(status, player);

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

  private static void renderExperienceStatus(
      EntropyStatusLayout statusLayout, LocalPlayer player, double entropy, boolean overCore) {
    EntropyExperienceView view = player.getData(EIDAttachments.ENTROPY_EXPERIENCE_VIEW);
    boolean coreActive = player.hasEffect(EIDEffects.ENTROPY_CHANGE_EFFECT);
    Component status;
    int color;
    var stability = player.getEffect(EIDEffects.CORE_STABILITY_EFFECT);
    if (coreActive && stability != null) {
      status =
          Component.translatable(
              "hud.entropy_ice_dragon.core.stable",
              Math.max(0, (stability.getDuration() + 19) / 20));
      color = 0xFF9EDFFF;
    } else if (coreActive && overCore && view.coreGraceTicks() < 60) {
      status =
          Component.translatable(
              "hud.entropy_ice_dragon.core.strain",
              formatValue((60 - view.coreGraceTicks()) / 20.0));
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
              && EntropyIceStackService.getStacks(player)
                  < EntropyIceStackService.getMaximumStacks();
      status =
          Component.translatable(
              accumulating
                  ? "hud.entropy_ice_dragon.crystallizing"
                  : "hud.entropy_ice_dragon.crystallizing_paused",
              view.crystallizationTicks() * 100 / 400);
      color = 0xFFC5F3FF;
    } else {
      return;
    }
    statusLayout.row(status, color);
  }

  private static void renderAvatarDebt(EntropyStatusLayout status, LocalPlayer player) {
    if (!EntropyIceAvatarService.hasSyncedVisual(player)
        || player.hasEffect(EIDEffects.EXILE_EFFECT)) {
      return;
    }
    var effect = player.getEffect(EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
    int remaining = effect == null ? 0 : Math.max(0, effect.getDuration());
    float debt = player.getData(EIDAttachments.ENTROPY_EXPERIENCE_VIEW).avatarDamage();
    status.row(
        Component.translatable(
            "hud.entropy_ice_dragon.avatar_debt", formatValue(debt), formatValue(remaining / 20.0)),
        remaining <= 100 ? 0xFFFFD17E : 0xFFC0E9FF);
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
      boolean shake,
      ActionPreview preview) {
    // 计算图标位置（屏幕右侧，类似饥饿条位置）
    int left = barRight();
    int top = Minecraft.getInstance().getWindow().getGuiScaledHeight() - rightHeight;
    boolean entropyBar = ENTROPY_TEXTURE.equals(texture);
    float phase = (float) Mth.clamp(level / 20.0, 0.0, 1.0);
    float pulse = 0.5F + 0.5F * (float) Math.sin(System.nanoTime() / 330_000_000.0);
    if (preview != null) {
      // Texture-only blits do not enable blending in 1.21.1.
      graphics.flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
    }

    // 渲染10个图标，每个图标代表2熵值
    for (int i = 0; i < ICON_COUNT; ++i) {
      // The warning uses real entropy, while only icon fill is interpolated.
      int offset = 0;
      if (shake && player.tickCount % 10 < 5) {
        offset = (player.tickCount + i) % 3 - 1;
      }

      int x = left - i * ICON_SPACING - ICON_SIZE;
      int y = top + offset;
      if (entropyBar) {
        graphics.setColor(0.78F + phase * 0.18F, 0.96F - phase * 0.15F, 1.0F, 1.0F);
      }
      blitIconFrame(graphics, texture, x, y, EMPTY_FRAME_U);
      int start = ICON_SIZE - iconFillWidth(level, i);
      if (preview == null) {
        blitFilledSlice(graphics, texture, x, y, start, ICON_SIZE);
      } else {
        // Leave only the decreasing interval empty so its full texture can visibly pulse.
        // Filling the other slices preserves the actual bar's interpolation.
        int removedStart = ICON_SIZE - iconFillWidth(preview.decreaseHigh(), i);
        int removedEnd = ICON_SIZE - iconFillWidth(preview.decreaseLow(), i);
        if (removedStart < removedEnd) {
          blitFilledSlice(graphics, texture, x, y, start, Math.min(removedStart, ICON_SIZE));
          blitFilledSlice(graphics, texture, x, y, Math.max(start, removedEnd), ICON_SIZE);
        } else {
          blitFilledSlice(graphics, texture, x, y, start, ICON_SIZE);
        }
        // Finish each icon before the next one: 9-pixel icons overlap at 8-pixel spacing.
        previewSegment(graphics, preview.from(), preview.immediate(), i, x, y, false, pulse);
        previewSegment(graphics, preview.immediate(), preview.eventual(), i, x, y, true, pulse);
      }
    }
    if (entropyBar) {
      graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
    if (preview != null) {
      RenderSystem.disableBlend();
    }
  }

  private static ActionPreview actionPreview(LocalPlayer player, double entropy) {
    double castingDelta = EntropyCastPreview.entropyDelta(player);
    if (Double.isFinite(castingDelta)) {
      double result = EntropyAttachmentHandler.clamp(entropy + castingDelta);
      return new ActionPreview(
          entropy,
          result,
          result,
          Component.translatable(
              "hud.entropy_ice_dragon.preview.cast", signed(result - entropy), formatValue(result)),
          castingDelta > 0 ? 0xFFD38AFF : 0xFF9EDFFF);
    }
    if (EntropyCastPreview.isCasting(player)) {
      return null;
    }
    ItemStack held = player.isUsingItem() ? player.getUseItem() : player.getMainHandItem();
    var food =
        EntropyFoodService.profile(
            player, BuiltInRegistries.ITEM.getKey(held.getItem()).toString());
    if (food == null && !player.isUsingItem()) {
      held = player.getOffhandItem();
      food =
          EntropyFoodService.profile(
              player, BuiltInRegistries.ITEM.getKey(held.getItem()).toString());
    }
    if (food == null || (food.immediateEntropy() == 0.0 && food.slowEntropy() == 0.0)) {
      return null;
    }
    double immediate = EntropyAttachmentHandler.clamp(entropy + food.immediateEntropy());
    double eventual =
        food.entropyTicks() > 0
            ? EntropyAttachmentHandler.clamp(immediate + food.slowEntropy())
            : immediate;
    Component text =
        food.entropyTicks() > 0
            ? Component.translatable(
                "hud.entropy_ice_dragon.preview.food_slow",
                signed(immediate - entropy),
                signed(eventual - immediate),
                food.entropyTicks() / 20)
            : Component.translatable(
                "hud.entropy_ice_dragon.preview.food", signed(immediate - entropy));
    return new ActionPreview(
        entropy,
        immediate,
        eventual,
        text,
        food.immediateEntropy() + food.slowEntropy() > 0 ? 0xFFD38AFF : 0xFF9EDFFF);
  }

  private static void previewSegment(
      GuiGraphics graphics,
      double from,
      double to,
      int icon,
      int x,
      int y,
      boolean buffered,
      float pulse) {
    int a = iconFillWidth(from, icon);
    int b = iconFillWidth(to, icon);
    if (a == b) {
      return;
    }
    boolean gaining = to > from;
    // Average the last two brightness tunings, then widen the pulse around that midpoint by 20%.
    float midpoint = gaining ? (buffered ? 0.4183F : 0.5747F) : (buffered ? 0.5258F : 0.5872F);
    float amplitude =
        gaining ? (buffered ? 0.194856F : 0.257304F) : (buffered ? 0.119856F : 0.194304F);
    float alpha = midpoint + amplitude * (pulse * 2.0F - 1.0F);
    graphics.setColor(gaining ? 0.975F : 0.785F, gaining ? 0.765F : 0.95F, 1.0F, alpha);
    blitFilledSlice(
        graphics, ENTROPY_TEXTURE, x, y, ICON_SIZE - Math.max(a, b), ICON_SIZE - Math.min(a, b));
  }

  private static int iconFillWidth(double level, int icon) {
    return (int) Math.round(Mth.clamp((level - icon * 2.0) / 2.0, 0.0, 1.0) * ICON_SIZE);
  }

  private static void blitFilledSlice(
      GuiGraphics graphics, ResourceLocation texture, int x, int y, int start, int end) {
    if (start >= end) {
      return;
    }
    int width = end - start;
    graphics.blit(
        texture,
        x + start,
        y,
        width,
        ICON_SIZE,
        FULL_FRAME_U + start,
        0,
        width,
        ICON_SIZE,
        TEXTURE_WIDTH,
        TEXTURE_HEIGHT);
  }

  private record ActionPreview(
      double from, double immediate, double eventual, Component text, int color) {
    double decreaseHigh() {
      return Math.max(from > immediate ? from : 0.0, immediate > eventual ? immediate : 0.0);
    }

    double decreaseLow() {
      return Math.min(from > immediate ? immediate : 20.0, immediate > eventual ? eventual : 20.0);
    }
  }

  private static String signed(double value) {
    return String.format(Locale.ROOT, "%+.1f", value);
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
