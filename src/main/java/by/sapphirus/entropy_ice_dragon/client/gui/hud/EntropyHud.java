package by.sapphirus.entropy_ice_dragon.client.gui.hud;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attribute.EIDAttributes;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/** 自定义龙种属性条HUD */
public class EntropyHud {
    // 属性类型常量
    public static final String MANA_TYPE = "mana";
    public static final String RAGE_TYPE = "rage";

    public static void render(@NotNull final GuiGraphics graphics, @NotNull final DeltaTracker tracker) {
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

        //// 获取属性值（示例：魔力和怒气）
        //float manaValue = getManaValue(player); // 0.0-1.0
        //float rageValue = getRageValue(player); // 0.0-1.0

        double entropy = getEntropyValue(player);

        int rightHeight = Minecraft.getInstance().gui.rightHeight;

        //// 渲染魔力条（类似饥饿条样式）
        //if (manaValue < 1.0f) {
        //    renderLikeHungerBar(graphics, manaValue,
        //            Entropy_ice_dragon.res("textures/gui/custom/mana_icons.png"),
        //            rightHeight);
        //    rightHeight += 10;
        //}
//
        //// 渲染怒气条（普通供应条样式）
        //if (rageValue > 0) {
        //    renderNormalBar(graphics, rageValue,
        //            Entropy_ice_dragon.res("textures/gui/custom/rage_icons.png"),
        //            rightHeight);
        //    rightHeight += 10;
        //}

        if (entropy >= 0) {
            renderEntropyBar(graphics, entropy,
                    Entropy_ice_dragon.res("textures/gui/custom/entropy.png"),
                    rightHeight);
            rightHeight += 10;
        }

        // 更新原版HUD高度偏移
        Minecraft.getInstance().gui.rightHeight = rightHeight;
    }

    private static void renderLikeHungerBar(GuiGraphics graphics, double value,
                                            ResourceLocation texture, int rightHeight) {
        int foodLevel = Mth.ceil(value * 20); // 转换为0-20级

        int left = Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2 + 91;
        int top = Minecraft.getInstance().getWindow().getGuiScaledHeight() - rightHeight;

        for (int i = 0; i < 10; ++i) {
            // 抖动效果：低值时抖动
            int offset = 0;
            if (value < 0.3f && Minecraft.getInstance().player.tickCount % 10 < 5) {
                offset = Minecraft.getInstance().player.level().random.nextInt(3) - 1;
            }

            int uOffset;
            if (i * 2 + 1 < foodLevel) {
                uOffset = 0; // 满
            } else if (i * 2 + 1 == foodLevel) {
                uOffset = 9; // 半满
            } else {
                uOffset = 18; // 空
            }

            graphics.blit(texture,
                    left - i * 8 - 9, top + offset,
                    9, 9, uOffset, 0, 9, 9, 27, 9);
        }
    }

    private static void renderEntropyBar(GuiGraphics graphics, double entropy, ResourceLocation texture,int rightHeight) {
        // 计算图标位置（屏幕右侧，类似饥饿条位置）
        int left = Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2 + 91;
        int top = Minecraft.getInstance().getWindow().getGuiScaledHeight() - rightHeight;

        // 将熵值四舍五入到最近的整数
        int entropyLevel = (int) Math.round(entropy);

        // 渲染10个图标，每个图标代表2熵值
        for (int i = 0; i < 10; ++i) {
            // 计算当前图标代表的熵值范围
            int minEntropyForFull = (i * 2) + 2;  // 需要这个值才能显示满图标
            int halfEntropy = (i * 2) + 1;        // 显示半满图标的熵值

            // 抖动效果：熵值低于4时抖动
            int offset = 0;
            if (entropyLevel < 4 && Minecraft.getInstance().player.tickCount % 10 < 5) {
                offset = Minecraft.getInstance().player.level().random.nextInt(3) - 1;
            }

            int uOffset;
            if (entropyLevel >= minEntropyForFull) {
                // 满图标：熵值 >= (i*2)+2
                uOffset = 0;
            } else if (entropyLevel == halfEntropy) {
                // 半满图标：熵值 == (i*2)+1
                uOffset = 9;
            } else {
                // 空图标：熵值 <= i*2
                uOffset = 18;
            }

            // 绘制图标
            graphics.blit(texture,
                    left - i * 8 - 9, top + offset,
                    9, 9, uOffset, 0, 9, 9, 27, 9);
        }
    }

    // === 你需要自己实现的部分 ===

    //private static boolean isYourCustomDragon(LocalPlayer player) {
    //    // 这里实现你的龙种判断逻辑
    //    // 示例：检查玩家NBT标签或能力
    //    return player.getPersistentData().getBoolean("is_custom_dragon");
    //}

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
        return player.getAttribute(EIDAttributes.ENTROPY).getValue();
    }
}