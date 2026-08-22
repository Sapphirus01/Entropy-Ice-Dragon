package by.sapphirus.entropy_ice_dragon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes only the vanilla renderer transforms needed by the exile projection pass. */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererInvoker<T extends LivingEntity> {
  @Invoker("getBob")
  float entropyIceDragon$getBob(T entity, float partialTick);

  @Invoker("setupRotations")
  void entropyIceDragon$setupRotations(
      T entity, PoseStack poseStack, float bob, float bodyYaw, float partialTick, float scale);

  @Invoker("scale")
  void entropyIceDragon$scale(T entity, PoseStack poseStack, float partialTick);
}
