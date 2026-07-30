package by.sapphirus.entropy_ice_dragon.mixin;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

  @Shadow @Nullable private ItemStack itemActivationItem;

  @Shadow private int itemActivationTicks;

  @Shadow @Final private Minecraft minecraft;

  /** 拦截 displayItemActivation 方法 注意：方法名保持不变，因为 Mojang 映射下也叫这个 */
  @Inject(method = "displayItemActivation", at = @At("HEAD"), cancellable = true)
  private void onDisplayItemActivation(ItemStack stack, CallbackInfo ci) {
    if (stack.is(Items.TOTEM_OF_UNDYING)) {
      Entity cameraEntity = this.minecraft.getCameraEntity();

      if (cameraEntity instanceof Player player) {
        Boolean isCustomRevival =
            player.getData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL);

        if (isCustomRevival != null && isCustomRevival) {
          player.setData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL, false);

          // 复活被动，可将弹出物品替换为你的自定义物品
          ItemStack customStack = new ItemStack(Items.DRAGON_EGG);
          this.itemActivationItem = customStack;
          this.itemActivationTicks = 40;

          ci.cancel();
        }
      }
    }
  }
}
