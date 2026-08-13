package by.sapphirus.entropy_ice_dragon.item;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity.GameplaySource;
import by.sapphirus.entropy_ice_dragon.item.custom.EntropyIcicleItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class EIDItems {
  // 添加物品延迟注册器
  public static final DeferredRegister.Items ITEMS =
      DeferredRegister.createItems(Entropy_ice_dragon.MODID);

  // 注册模组物品
  public static final DeferredItem<Item> ENTROPY_ICE_DRAGON =
      ITEMS.register("entropy_ice_dragon", () -> new Item(new Item.Properties()));

  public static final DeferredItem<Item> TEST =
      ITEMS.register("test", () -> new Item(new Item.Properties()));

  // 注册熵冰飞弹弹射物物品
  public static final DeferredItem<Item> ENTROPY_ICICLE =
      ITEMS.register(
          "entropy_icicle",
          () ->
              new EntropyIcicleItem(
                  new Item.Properties().stacksTo(16), GameplaySource.CONDENSATION_NORMAL, 1, 3));

  public static final DeferredItem<Item> ENTROPY_CHAOS_ICICLE =
      ITEMS.register(
          "entropy_chaos_icicle",
          () ->
              new EntropyIcicleItem(
                  new Item.Properties().stacksTo(16), GameplaySource.CONDENSATION_CHAOS, 1, 1));

  // 注册事件线路
  public static void register(IEventBus eventBus) {
    ITEMS.register(eventBus);
  }
}
