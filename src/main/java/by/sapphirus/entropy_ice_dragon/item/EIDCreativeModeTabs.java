package by.sapphirus.entropy_ice_dragon.item;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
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
                  .icon(() -> new ItemStack(EIDItems.ENTROPY_ICE_DRAGON.get()))
                  .title(
                      Component.translatable(
                          "creativetab.entropy_ice_dragon.entropy_ice_dragon_items"))
                  .displayItems(
                      ((itemDisplayParameters, output) -> {
                        output.accept(EIDItems.ENTROPY_ICE_DRAGON);
                        output.accept(EIDItems.TEST);
                        output.accept(EIDItems.ENTROPY_ICICLE);
                        output.accept(EIDItems.ENTROPY_CHAOS_ICICLE);
                      }))
                  .build());

  public static void register(IEventBus eventBus) {
    CREATIVE_MODE_TAB.register(eventBus);
  }
}
