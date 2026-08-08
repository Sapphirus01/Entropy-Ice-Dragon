package by.sapphirus.entropy_ice_dragon;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attribute.EIDAttributes;
import by.sapphirus.entropy_ice_dragon.client.particle.FadeInSnowflakeParticle;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.entity.client.EntropyIcicleRenderer;
import by.sapphirus.entropy_ice_dragon.item.EIDCreativeModeTabs;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.network.LeftClickEmptyPayload;
import by.sapphirus.entropy_ice_dragon.particle.EIDParticles;
import by.sapphirus.entropy_ice_dragon.sound.EIDSounds;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(Entropy_ice_dragon.MODID)
public class Entropy_ice_dragon {
  // Define mod id in a common place for everything to reference
  public static final String MODID = "entropy_ice_dragon";
  // Directly reference a slf4j logger
  private static final Logger LOGGER = LogUtils.getLogger();
  // Create a Deferred Register to hold Blocks which will all be registered under the
  // "entropy_ice_dragon" namespace
  public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
  // Create a Deferred Register to hold Items which will all be registered under the
  // "entropy_ice_dragon" namespace
  public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
  // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the
  // "entropy_ice_dragon" namespace
  public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
      DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

  //  // Creates a new Block with the id "entropy_ice_dragon:example_block", combining the namespace
  // and
  //  // path
  //  public static final DeferredBlock<Block> EXAMPLE_BLOCK =
  //      BLOCKS.registerSimpleBlock(
  //          "example_block", BlockBehaviour.Properties.of().mapColor(MapColor.STONE));
  //  // Creates a new BlockItem with the id "entropy_ice_dragon:example_block", combining the
  // namespace
  //  // and path
  //  public static final DeferredItem<BlockItem> EXAMPLE_BLOCK_ITEM =
  //      ITEMS.registerSimpleBlockItem("example_block", EXAMPLE_BLOCK);
  //
  //  // Creates a new food item with the id "entropy_ice_dragon:example_id", nutrition 1 and
  // saturation
  //  // 2
  //  public static final DeferredItem<Item> EXAMPLE_ITEM =
  //      ITEMS.registerSimpleItem(
  //          "example_item",
  //          new Item.Properties()
  //              .food(
  //                  new FoodProperties.Builder()
  //                      .alwaysEdible()
  //                      .nutrition(1)
  //                      .saturationModifier(2f)
  //                      .build()));

  //  // Creates a creative tab with the id "entropy_ice_dragon:example_tab" for the example item,
  // that
  //  // is placed after the combat tab
  //  public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLE_TAB =
  //      CREATIVE_MODE_TABS.register(
  //          "example_tab",
  //          () ->
  //              CreativeModeTab.builder()
  //                  .title(Component.translatable("itemGroup.entropy_ice_dragon"))
  //                  .withTabsBefore(CreativeModeTabs.COMBAT)
  //                  .icon(() -> EXAMPLE_ITEM.get().getDefaultInstance())
  //                  .displayItems(
  //                      (parameters, output) -> {
  //                        output.accept(
  //                            EXAMPLE_ITEM
  //                                .get()); // Add the example item to the tab. For your own tabs,
  // this
  //                        // method is preferred over the event
  //                      })
  //                  .build());

  // The constructor for the mod class is the first code that is run when your mod is loaded.
  // FML will recognize some parameter types like IEventBus or ModContainer and pass them in
  // automatically.
  public Entropy_ice_dragon(IEventBus modEventBus, ModContainer modContainer) {
    // Register the commonSetup method for modloading
    modEventBus.addListener(this::commonSetup);

    // Register ourselves for server and other game events we are interested in.
    // Note that this is necessary if and only if we want *this* class (Entropy_ice_dragon) to
    // respond directly to events.
    // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like
    // onServerStarting() below.
    NeoForge.EVENT_BUS.register(this);

    // 将延迟注册添加到事件线路中完成模组物品注册
    EIDItems.register(modEventBus);

    // 将延迟注册添加到事件线路中完成模组效果注册
    EIDEffects.register(modEventBus);

    // 将延迟注册添加到事件线路中完成模组属性注册
    EIDAttributes.register(modEventBus);

    // 将延迟注册添加到事件线路中完成模组附件注册
    EIDAttachments.register(modEventBus);

    // 将延迟注册添加到事件线路中完成模组创造模式标签页注册
    EIDCreativeModeTabs.register(modEventBus);

    // 将延迟注册添加到事件线路中完成模组实体注册
    EIDEntities.register(modEventBus);

    // 将延迟注册添加到事件线路中完成模组粒子效果注册
    EIDParticles.register(modEventBus);

    // 将延迟注册添加到事件线路中完成模组声音注册
    EIDSounds.register(modEventBus);

    // Register the Deferred Register to the mod event bus so blocks get registered
    BLOCKS.register(modEventBus);
    // Register the Deferred Register to the mod event bus so items get registered
    ITEMS.register(modEventBus);
    // Register the Deferred Register to the mod event bus so tabs get registered
    CREATIVE_MODE_TABS.register(modEventBus);

    // Register the item to a creative tab
    modEventBus.addListener(this::addCreative);

    // Register our mod's ModConfigSpec so that FML can create and load the config file for us
    modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
  }

  private void commonSetup(final FMLCommonSetupEvent event) {
    // Some common setup code
    LOGGER.info("HELLO FROM COMMON SETUP");

    if (Config.logDirtBlock)
      LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));

    LOGGER.info(Config.magicNumberIntroduction + Config.magicNumber);

    Config.items.forEach((item) -> LOGGER.info("ITEM >> {}", item.toString()));
  }

  // Add the example block item to the building blocks tab
  private void addCreative(BuildCreativeModeTabContentsEvent event) {
    // if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) event.accept(EXAMPLE_BLOCK_ITEM);

    // 将物品注册入创造模式标签页
    // if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
    //  event.accept(EIDItems.ENTROPY_ICE_DRAGON);
    //  event.accept(EIDItems.TEST);
    // }
  }

  // You can use SubscribeEvent and let the Event Bus discover methods to call
  @SubscribeEvent
  public void onServerStarting(ServerStartingEvent event) {
    // Do something when the server starts
    LOGGER.info("HELLO from server starting");
  }

  // You can use EventBusSubscriber to automatically register all static methods in the class
  // annotated with @SubscribeEvent
  @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
  public static class ClientModEvents {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
      EntityRenderers.register(EIDEntities.ENTROPY_ICICLE.get(), EntropyIcicleRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
      // 注册粒子对应的工厂（Provider）
      event.registerSpriteSet(
          EIDParticles.FADE_IN_SNOWFLAKE.get(), FadeInSnowflakeParticle.Provider::new);
    }
  }

  // 注册网络包
  @EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
  public static class NetworkRegistration {
    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
      final PayloadRegistrar registrar = event.registrar(Entropy_ice_dragon.MODID);

      registrar.playToServer(
          LeftClickEmptyPayload.TYPE,
          LeftClickEmptyPayload.STREAM_CODEC,
          LeftClickEmptyPayload::handle);
    }
  }

  public static ResourceLocation addonId(final String path) {
    return ResourceLocation.fromNamespaceAndPath(MODID, path);
  }

  public static ResourceLocation dragonSurvivalId(final String path) {
    return ResourceLocation.fromNamespaceAndPath("dragonsurvival", path);
  }

  /**
   * @deprecated Use {@link #addonId(String)} or {@link #dragonSurvivalId(String)} explicitly.
   */
  @Deprecated(forRemoval = false)
  public static ResourceLocation res(final String path) {
    return dragonSurvivalId(path);
  }
}
