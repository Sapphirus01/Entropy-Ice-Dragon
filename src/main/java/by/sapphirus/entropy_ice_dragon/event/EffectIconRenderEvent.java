package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public class EffectIconRenderEvent {
  @SubscribeEvent
  public static void onRegisterExtensions(RegisterClientExtensionsEvent event) {
    // event.registerMobEffect(
    //    new IClientMobEffectExtensions() {
    //      // 隐藏背包效果图标
    //      @Override
    //      public boolean isVisibleInInventory(@NotNull MobEffectInstance instance) {
    //        return false;
    //      }
    //
    //      // 隐藏游戏界面效果图标
    //      @Override
    //      public boolean isVisibleInGui(@NotNull MobEffectInstance instance) {
    //        return false;
    //      }
    //    },
    //    EIDEffects.ENTROPY_ICE_AVATAR_EFFECT);
  }
}
