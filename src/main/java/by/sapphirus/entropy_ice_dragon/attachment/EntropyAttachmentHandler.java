package by.sapphirus.entropy_ice_dragon.attachment;

import net.minecraft.world.entity.player.Player;

public class EntropyAttachmentHandler {
  // default private constructor to prevent instantiation
  private EntropyAttachmentHandler() {}

  // 设置最值
  // Make the bound value the private static final variable of the class
  private static final double MAX = 20.0;
  private static final double MIN = 0.0;

  // 获取玩家的熵值
  // static getter method which can be used in the static context
  public static double getEntropy(Player player) {
    return player.getData(EIDAttachments.ENTROPY);
  }

  // 增加熵值
  // TODO: It's very strange that this method not only adds entropy but also returns the new value
  // TODO: Consider separating the concerns by creating a separate method for adding entropy and
  // TODO: another for retrieving the new value after addition.
  public static void addEntropy(Player player, double amount) {
    var currentEntropy = player.getData(EIDAttachments.ENTROPY);
    setEntropy(player, clamp(currentEntropy + amount));
  }

  // 设置熵值
  // static setter method which can be used in the static context
  public static void setEntropy(Player player, double value) {
    player.setData(EIDAttachments.ENTROPY, clamp(value));
  }

  public static double clamp(double value) {
    return Math.clamp(value, MIN, MAX);
  }
}
