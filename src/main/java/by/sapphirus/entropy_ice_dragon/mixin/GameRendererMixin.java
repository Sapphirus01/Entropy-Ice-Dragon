package by.sapphirus.entropy_ice_dragon.mixin;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

  @Unique private boolean entropyIceDragon$customRevivalActivation;

  @Shadow @Nullable private ItemStack itemActivationItem;

  @Shadow private int itemActivationTicks;

  @Shadow @Final private Minecraft minecraft;

  /** 拦截 displayItemActivation 方法 注意：方法名保持不变，因为 Mojang 映射下也叫这个 */
  @Inject(method = "displayItemActivation", at = @At("HEAD"), cancellable = true)
  private void onDisplayItemActivation(ItemStack stack, CallbackInfo ci) {
    this.entropyIceDragon$customRevivalActivation = false;
    if (stack.is(Items.TOTEM_OF_UNDYING)) {
      Entity cameraEntity = this.minecraft.getCameraEntity();

      if (cameraEntity instanceof Player player) {
        Boolean isCustomRevival =
            player.getData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL);

        if (isCustomRevival != null && isCustomRevival) {
          // Revival has no synchronized reverse-scale cast appearance. Use the stable first scale
          // model, matching legacy casts, without rerolling artwork or writing client player data.
          ItemStack customStack = EIDItems.ENTROPY_ICICLE.get().getDefaultInstance();
          customStack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));
          this.itemActivationItem = customStack;
          this.itemActivationTicks = 40;
          this.entropyIceDragon$customRevivalActivation = true;

          ci.cancel();
        }
      }
    }
  }

  @WrapOperation(
      method = "renderItemActivationAnimation",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"),
      require = 1)
  private void entropyIceDragon$scaleCustomRevivalActivation(
      PoseStack poseStack, float x, float y, float z, Operation<Void> original) {
    float multiplier = this.entropyIceDragon$customRevivalActivation ? 0.5F : 1.0F;
    original.call(poseStack, x * multiplier, y * multiplier, z * multiplier);
  }
}
