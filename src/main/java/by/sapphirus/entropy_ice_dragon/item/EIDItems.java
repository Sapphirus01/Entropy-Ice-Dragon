package by.sapphirus.entropy_ice_dragon.item;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.block.EIDBlocks;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity.GameplaySource;
import by.sapphirus.entropy_ice_dragon.item.custom.EntropyIcicleItem;
import by.sapphirus.entropy_ice_dragon.item.custom.SpecialFoodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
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

  public static final DeferredItem<Item> ENTROPY_FROST_BERRY =
      ITEMS.register("entropy_frost_berry", () -> new SpecialFoodItem(new Item.Properties()));

  public static final DeferredItem<Item> ENTROPY_FROST_BERRY_SEEDS =
      ITEMS.register(
          "entropy_frost_berry_seeds",
          () ->
              new ItemNameBlockItem(
                  EIDBlocks.ENTROPY_FROST_BERRY_BUSH.get(), new Item.Properties()));
  public static final DeferredItem<Item> CRYSTALLINE_MINT = registerIngredient("crystalline_mint");
  public static final DeferredItem<Item> FROST_HONEY = registerIngredient("frost_honey");
  public static final DeferredItem<Item> ECHO_ICE_MARROW = registerIngredient("echo_ice_marrow");
  public static final DeferredItem<Item> GOLDEN_SCALE_CRISP = registerFood("golden_scale_crisp");
  public static final DeferredItem<Item> FROST_BERRY_FISH = registerFood("frost_berry_fish");
  public static final DeferredItem<Item> ECHO_MARROW_SOUP = registerFood("echo_marrow_soup");
  public static final DeferredItem<Item> DUAL_PHASE_CUP = registerFood("dual_phase_cup");

  public static final DeferredItem<Item> ENTROPY_ICE_DRAGON_TREAT =
      ITEMS.register("entropy_ice_dragon_treat", () -> new SpecialFoodItem(new Item.Properties()));

  public static final DeferredItem<Item> RIFT_PEPPER_SKEWER = registerFood("rift_pepper_skewer");
  public static final DeferredItem<Item> CHAOS_CRYSTAL_CANDY = registerFood("chaos_crystal_candy");
  public static final DeferredItem<Item> VOID_BERRY_PIE = registerFood("void_berry_pie");
  public static final DeferredItem<Item> UNSTABLE_CORE_FEAST = registerFood("unstable_core_feast");
  public static final DeferredItem<Item> ORDERED_SNOW_JELLY = registerFood("ordered_snow_jelly");
  public static final DeferredItem<Item> CRYSTALLINE_MINT_CAKE =
      registerFood("crystalline_mint_cake");
  public static final DeferredItem<Item> TIMELINE_SORBET = registerFood("timeline_sorbet");
  public static final DeferredItem<Item> ABSOLUTE_ZERO_PLATTER =
      registerFood("absolute_zero_platter");
  public static final DeferredItem<Item> MANA_FROST_COOKIE = registerFood("mana_frost_cookie");
  public static final DeferredItem<Item> ARCANE_ICE_PUDDING = registerFood("arcane_ice_pudding");
  public static final DeferredItem<Item> CONDENSED_MANA_ICE_CRYSTAL =
      registerFood("condensed_mana_ice_crystal");
  public static final DeferredItem<Item> CORE_STABILIZER_TART =
      registerFood("core_stabilizer_tart");
  public static final DeferredItem<Item> THERMAL_SEAL_JELLY = registerFood("thermal_seal_jelly");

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

  private static DeferredItem<Item> registerFood(String name) {
    return ITEMS.register(name, () -> new SpecialFoodItem(new Item.Properties()));
  }

  private static DeferredItem<Item> registerIngredient(String name) {
    return ITEMS.register(name, () -> new Item(new Item.Properties()));
  }

  // 注册事件线路
  public static void register(IEventBus eventBus) {
    ITEMS.register(eventBus);
  }
}
