package by.sapphirus.entropy_ice_dragon;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attribute.EIDAttributes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.item.EIDCreativeModeTabs;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.network.EntropyExperienceSyncPayload;
import by.sapphirus.entropy_ice_dragon.network.LeftClickEmptyPayload;
import by.sapphirus.entropy_ice_dragon.network.PlayerAttachmentSyncPayload;
import by.sapphirus.entropy_ice_dragon.particle.EIDParticles;
import by.sapphirus.entropy_ice_dragon.sound.EIDSounds;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(Entropy_ice_dragon.MODID)
public class Entropy_ice_dragon {
  // Define mod id in a common place for everything to reference
  public static final String MODID = "entropy_ice_dragon";

  // The constructor for the mod class is the first code that is run when your mod is loaded.
  public Entropy_ice_dragon(IEventBus modEventBus) {
    by.sapphirus.entropy_ice_dragon.block.EIDBlocks.register(modEventBus);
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
      registrar.playToClient(
          PlayerAttachmentSyncPayload.TYPE,
          PlayerAttachmentSyncPayload.STREAM_CODEC,
          PlayerAttachmentSyncPayload::handle);
      registrar.playToClient(
          EntropyExperienceSyncPayload.TYPE,
          EntropyExperienceSyncPayload.STREAM_CODEC,
          EntropyExperienceSyncPayload::handle);
      registrar.playToClient(
          by.sapphirus.entropy_ice_dragon.network.EntropyFoodSyncPayload.TYPE,
          by.sapphirus.entropy_ice_dragon.network.EntropyFoodSyncPayload.STREAM_CODEC,
          by.sapphirus.entropy_ice_dragon.network.EntropyFoodSyncPayload::handle);
      registrar.playToClient(
          by.sapphirus.entropy_ice_dragon.network.EntropyBreathPhasePayload.TYPE,
          by.sapphirus.entropy_ice_dragon.network.EntropyBreathPhasePayload.STREAM_CODEC,
          by.sapphirus.entropy_ice_dragon.network.EntropyBreathPhasePayload::handle);
      registrar.playToClient(
          by.sapphirus.entropy_ice_dragon.network.EntropyMealVisualPayload.TYPE,
          by.sapphirus.entropy_ice_dragon.network.EntropyMealVisualPayload.STREAM_CODEC,
          by.sapphirus.entropy_ice_dragon.network.EntropyMealVisualPayload::handle);
      registrar.playToClient(
          by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload.TYPE,
          by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload.STREAM_CODEC,
          by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload::handle);
      registrar.playToClient(
          by.sapphirus.entropy_ice_dragon.network.EntropySkillVisualPayload.TYPE,
          by.sapphirus.entropy_ice_dragon.network.EntropySkillVisualPayload.STREAM_CODEC,
          by.sapphirus.entropy_ice_dragon.network.EntropySkillVisualPayload::handle);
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
