package by.sapphirus.entropy_ice_dragon.item;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateHandler;
import by.dragonsurvivalteam.dragonsurvival.registry.DSItems;
import by.dragonsurvivalteam.dragonsurvival.registry.data_components.DSDataComponents;
import by.dragonsurvivalteam.dragonsurvival.registry.data_components.DragonSoulData;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class EIDCreativeModeTabs {
  public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TAB =
      DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Entropy_ice_dragon.MODID);

  public static final Supplier<CreativeModeTab> ENTROPY_ICE_DRAGON_ITEMS_TAB =
      CREATIVE_MODE_TAB.register(
          "entropoy_ice_dragon_items_tab",
          () ->
              CreativeModeTab.builder()
                  .icon(EIDCreativeModeTabs::createEntropyIceDragonSoulIcon)
                  .title(
                      Component.translatable(
                          "creativetab.entropy_ice_dragon.entropy_ice_dragon_items"))
                  .displayItems(
                      ((itemDisplayParameters, output) -> {
                        output.accept(EIDItems.ENTROPY_FROST_BERRY);
                        output.accept(EIDItems.ENTROPY_FROST_BERRY_SEEDS);
                        output.accept(EIDItems.CRYSTALLINE_MINT);
                        output.accept(EIDItems.FROST_HONEY);
                        output.accept(EIDItems.ECHO_ICE_MARROW);
                        output.accept(EIDItems.GOLDEN_SCALE_CRISP);
                        output.accept(EIDItems.FROST_BERRY_FISH);
                        output.accept(EIDItems.ECHO_MARROW_SOUP);
                        output.accept(EIDItems.DUAL_PHASE_CUP);
                        output.accept(EIDItems.ENTROPY_ICE_DRAGON_TREAT);
                        output.accept(EIDItems.RIFT_PEPPER_SKEWER);
                        output.accept(EIDItems.CHAOS_CRYSTAL_CANDY);
                        output.accept(EIDItems.VOID_BERRY_PIE);
                        output.accept(EIDItems.UNSTABLE_CORE_FEAST);
                        output.accept(EIDItems.ORDERED_SNOW_JELLY);
                        output.accept(EIDItems.CRYSTALLINE_MINT_CAKE);
                        output.accept(EIDItems.TIMELINE_SORBET);
                        output.accept(EIDItems.ABSOLUTE_ZERO_PLATTER);
                        output.accept(EIDItems.MANA_FROST_COOKIE);
                        output.accept(EIDItems.ARCANE_ICE_PUDDING);
                        output.accept(EIDItems.CONDENSED_MANA_ICE_CRYSTAL);
                        output.accept(EIDItems.CORE_STABILIZER_TART);
                        output.accept(EIDItems.THERMAL_SEAL_JELLY);
                        output.accept(EIDItems.ENTROPY_ICICLE);
                        output.accept(EIDItems.ENTROPY_CHAOS_ICICLE);
                      }))
                  .build());

  private static ItemStack createEntropyIceDragonSoulIcon() {
    CompoundTag dragonData = new CompoundTag();
    dragonData.putString(
        DragonStateHandler.DRAGON_SPECIES,
        Entropy_ice_dragon.dragonSurvivalId("entropy_ice_dragon").toString());
    ItemStack icon = new ItemStack(DSItems.DRAGON_SOUL.value());
    icon.set(
        DSDataComponents.DRAGON_SOUL.get(), new DragonSoulData(dragonData, new CompoundTag(), 1.0));
    return icon;
  }

  public static void register(IEventBus eventBus) {
    CREATIVE_MODE_TAB.register(eventBus);
  }
}
