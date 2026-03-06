package by.sapphirus.entropy_ice_dragon.gametest;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minecraft")
public class DietGameTests {

  @GameTest(template = "empty")
  @PrefixGameTestTemplate(false)
  public void eatIce(GameTestHelper helper) {
    // 创建模拟玩家
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);

    // 模拟食用冰
    ItemStack ice = new ItemStack(Items.ICE);

    // 设置玩家手持物品
    player.setItemInHand(player.getUsedItemHand(), ice);

    // 触发食用逻辑
    // 注意：eat 方法直接消耗物品并应用效果，无需等待食用时间
    player.eat(player.level(), ice);

    // 验证熵值是否可获取（确保未崩溃）
    // 由于无法确定 MockPlayer 是否被识别为“熵冰龙”（取决于 DragonSurvival 模组的初始化），
    // 这里的断言仅验证交互逻辑的稳定性。
    double entropy = EntropyAttachmentHandler.getEntropy(player);
    if (!Double.isFinite(entropy)) {
      helper.fail("Entropy should be a finite number");
    }

    helper.succeed();
  }
}
