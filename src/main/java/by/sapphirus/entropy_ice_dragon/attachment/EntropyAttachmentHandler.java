package by.sapphirus.entropy_ice_dragon.attachment;

import net.minecraft.world.entity.player.Player;

public class EntropyAttachmentHandler {
    // 设置最值
    public static final double MAX = 20.0;
    public static final double MIN = 0.0;

    // 获取玩家的熵值
    public static double getEntropy(Player player) {
        return player.getData(EIDAttachments.ENTROPY);
    }
    // 增加熵值
    public static double addEntropy(Player player, double amount) {
        double current = player.getData(EIDAttachments.ENTROPY);
        player.setData(EIDAttachments.ENTROPY, clamp(current + amount));
        return clamp(current + amount);
    }
    // 设置熵值
    public static void setEntropy(Player player, double value) {
        player.setData(EIDAttachments.ENTROPY, clamp(value));
    }

    public static double clamp(double value) {
        if (value <= MAX && value >= MIN) {
            return value;
        }
        else if (value > MAX) {
            return MAX;
        }
        else {
            return MIN;
        }
    }
}
