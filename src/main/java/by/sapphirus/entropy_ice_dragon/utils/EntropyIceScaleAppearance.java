package by.sapphirus.entropy_ice_dragon.utils;

import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** Server-selected scale artwork; the display ItemStack carries the appearance to clients. */
public final class EntropyIceScaleAppearance {
  private static final String APPEARANCE_TAG = "entropy_ice_dragon:reverse_scale_appearance";
  // 2 remains reserved for the entropy-order missile fragment.
  private static final int[] MODEL_DATA = {1, 3, 4, 5};

  private EntropyIceScaleAppearance() {}

  /** Called once after a new reverse-scale anchor is successfully established. */
  public static void beginCast(ServerPlayer player) {
    player.getPersistentData().putInt(APPEARANCE_TAG, randomModelData(player));
  }

  /** Rebuilds, reconnects and dimension changes reuse this cast's saved appearance. */
  public static ItemStack currentStack(ServerPlayer player) {
    int modelData = player.getPersistentData().getInt(APPEARANCE_TAG);
    if (!isScaleModelData(modelData)) {
      // Existing saves did not store an appearance and displayed the first scale model.
      modelData = MODEL_DATA[0];
      player.getPersistentData().putInt(APPEARANCE_TAG, modelData);
    }
    return createStack(modelData);
  }

  /** One burst shares one stack/model; it does not change an active reverse-scale cast. */
  public static ItemStack randomBurstStack(ServerPlayer player) {
    return createStack(randomModelData(player));
  }

  public static void copyForClone(ServerPlayer original, ServerPlayer clone, boolean wasDeath) {
    int modelData = original.getPersistentData().getInt(APPEARANCE_TAG);
    if (!wasDeath && isScaleModelData(modelData)) {
      clone.getPersistentData().putInt(APPEARANCE_TAG, modelData);
    } else {
      clone.getPersistentData().remove(APPEARANCE_TAG);
    }
  }

  private static ItemStack createStack(int modelData) {
    ItemStack stack = EIDItems.ENTROPY_ICICLE.get().getDefaultInstance();
    stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(modelData));
    return stack;
  }

  private static int randomModelData(ServerPlayer player) {
    return MODEL_DATA[player.getRandom().nextInt(MODEL_DATA.length)];
  }

  private static boolean isScaleModelData(int modelData) {
    return modelData == 1 || modelData == 3 || modelData == 4 || modelData == 5;
  }
}
