package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.network.EntropySkillVisualPayload;
import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** Server-authoritative resource transaction for entropy ice condensation. */
public final class EntropyIceCondensationService {
  private static final Logger LOGGER = LogUtils.getLogger();
  private static final int MIN_SKILL_LEVEL = 1;
  private static final int MAX_SKILL_LEVEL = 4;
  private static final int REQUIRED_STACKS = 3;
  private static final double CHAOS_ENTROPY_THRESHOLD = 17.0;
  private static final double ENTROPY_COST = 0.5;

  private EntropyIceCondensationService() {}

  public static boolean cast(ServerPlayer player, int abilityAmplifier) {
    if (!isValidCaster(player)
        || abilityAmplifier < MIN_SKILL_LEVEL - 1
        || abilityAmplifier > MAX_SKILL_LEVEL - 1
        || !EIDItems.ENTROPY_ICICLE.isBound()
        || !EIDItems.ENTROPY_CHAOS_ICICLE.isBound()
        || !EntropyIceStackService.hasAtLeast(player, REQUIRED_STACKS)) {
      return false;
    }

    int skillLevel = abilityAmplifier + 1;
    double entropySnapshot = EntropyAttachmentHandler.getEntropy(player);
    int roll = player.getRandom().nextInt(skillLevel + 1) + 2;
    boolean chaos = entropySnapshot >= CHAOS_ENTROPY_THRESHOLD;
    int outputCount = chaos ? Math.max(1, roll / 2) : roll;
    Item outputItem = chaos ? EIDItems.ENTROPY_CHAOS_ICICLE.get() : EIDItems.ENTROPY_ICICLE.get();

    try {
      if (!EntropyIceStackService.consumeStacks(player, REQUIRED_STACKS)) {
        return false;
      }
      EntropyAttachmentHandler.ChangeResult entropyChange =
          EntropyAttachmentHandler.subtractEntropy(player, ENTROPY_COST);
      if (!entropyChange.wasApplied()) {
        EntropyIceStackService.addStacks(player, REQUIRED_STACKS);
        return false;
      }

      boolean dropped = giveOrDrop(player, new ItemStack(outputItem, outputCount));
      EIDSoundscapes.playCrystalForm(player.serverLevel(), player.position(), chaos);
      EntropySkillVisualPayload.send(
          player,
          EntropySkillVisualPayload.Kind.CONDENSATION_COMPLETE,
          chaos,
          outputCount,
          dropped,
          Vec3.ZERO);
      return true;
    } catch (RuntimeException exception) {
      LOGGER.error("Entropy ice condensation failed for player {}", player.getUUID(), exception);
      throw exception;
    }
  }

  private static boolean giveOrDrop(ServerPlayer player, ItemStack output) {
    Inventory inventory = player.getInventory();
    while (!output.isEmpty()) {
      ItemStack oneItem = output.copyWithCount(1);
      if (inventory.getSlotWithRemainingSpace(oneItem) < 0 && inventory.getFreeSlot() < 0) {
        player.drop(output, false);
        return true;
      }
      if (!inventory.add(oneItem)) {
        player.drop(output, false);
        return true;
      }
      output.shrink(1);
    }
    return false;
  }

  private static boolean isValidCaster(ServerPlayer player) {
    return player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && !ExileService.isExiled(player)
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }
}
