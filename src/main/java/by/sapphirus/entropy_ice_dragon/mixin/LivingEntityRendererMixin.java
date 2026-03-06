package by.sapphirus.entropy_ice_dragon.mixin;

import java.util.List;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererMixin {

  @Accessor("layers")
  List<RenderLayer<?, ?>> getLayers();

  @Accessor("layers")
  void setLayers(List<RenderLayer<?, ?>> layers);
}
