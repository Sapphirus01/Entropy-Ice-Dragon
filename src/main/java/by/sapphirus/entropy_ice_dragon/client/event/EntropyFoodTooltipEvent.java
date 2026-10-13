package by.sapphirus.entropy_ice_dragon.client.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService.FoodProfile;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import by.dragonsurvivalteam.dragonsurvival.common.handlers.magic.ManaHandler;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyFoodTooltipEvent {
  private static final Set<String> INGREDIENTS = Set.of(
      "crystalline_mint", "frost_honey", "echo_ice_marrow", "entropy_frost_berry_seeds");
  private EntropyFoodTooltipEvent() {}

  @SubscribeEvent
  public static void onTooltip(ItemTooltipEvent event) {
    var itemId = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
    if (Entropy_ice_dragon.MODID.equals(itemId.getNamespace()) && INGREDIENTS.contains(itemId.getPath())) {
      event.getToolTip().add(Component.translatable(event.getItemStack().getDescriptionId() + ".description")
          .withStyle(ChatFormatting.GRAY));
    }
    Player player = event.getEntity();
    if (player == null || PlayerUtil.playerIsNotEntropyIceDragon(player)) {
      return;
    }
    FoodProfile food = EntropyFoodService.profile(player, itemId.toString());
    if (food == null) {
      return;
    }
    List<Component> lines = event.getToolTip();
    double before = EntropyAttachmentHandler.getEntropy(player);
    double after = EntropyAttachmentHandler.clamp(before + food.immediateEntropy());
    if (food.immediateEntropy() != 0) {
      add(lines, "entropy", number(before), number(after));
    }
    if (food.entropyTicks() > 0) {
      add(lines, "entropy_slow", signed(food.slowEntropy()), food.entropyTicks() / 20);
      add(lines, "replace_entropy", signed(EntropyFoodService.remainingEntropy(player)));
    }
    if (food.immediateMana() > 0) {
      add(lines, "mana", number(Math.min(food.immediateMana(),
          Math.max(0.0F, ManaHandler.getMaxMana(player) - ManaHandler.getCurrentMana(player)))));
    }
    if (food.manaTicks() > 0) {
      add(lines, "mana_slow", number(food.slowMana()), food.manaTicks() / 20);
      add(lines, "replace_mana", number(EntropyFoodService.remainingMana(player)));
    }
    if (food.storedMana() > 0) {
      add(lines, "stored_mana", number(food.storedMana()), number(EntropyFoodService.storedMana(player)));
    }
    if (food.breathLockTicks() > 0) {
      add(lines, "breath", number(before), food.breathLockTicks() / 20);
    }
    if (food.crystallizes()) {
      add(lines, "crystallize", Math.min((int) Math.floor(Math.max(0, before - after) / 2),
          EntropyIceStackService.getMaximumStacks() - EntropyIceStackService.getStacks(player)));
    }
    if (food.entropyTicks() > 0 || food.manaTicks() > 0) {
      add(lines, "overflow");
    }
    if (food.protection() == EntropyFoodService.Protection.CRYSTAL_SHELL) {
      add(lines, "shell", food.protectionTicks() / 20);
    }
  }

  private static void add(List<Component> lines, String key, Object... arguments) {
    lines.add(Component.translatable("tooltip.entropy_ice_dragon.food." + key, arguments)
        .withStyle(ChatFormatting.AQUA));
  }

  private static String number(double value) {
    return String.format(Locale.ROOT, "%.1f", value);
  }

  private static String signed(double value) {
    return String.format(Locale.ROOT, "%+.1f", value);
  }
}
