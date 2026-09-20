package by.sapphirus.entropy_ice_dragon.item.custom;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Food whose Dragon Survival diet entry supplies nutrition and eating behavior. */
public class SpecialFoodItem extends Item {
  public SpecialFoodItem(Properties properties) {
    super(properties);
  }

  @Override
  public void appendHoverText(
      ItemStack stack, Item.TooltipContext context, List<Component> tooltips, TooltipFlag flag) {
    super.appendHoverText(stack, context, tooltips, flag);
    tooltips.add(
        Component.translatable(getDescriptionId() + ".description").withStyle(ChatFormatting.GRAY));
  }
}
