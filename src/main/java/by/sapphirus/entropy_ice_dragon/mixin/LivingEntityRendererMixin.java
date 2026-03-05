package by.sapphirus.entropy_ice_dragon.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererMixin {

    @Accessor("layers")
    List<RenderLayer<?, ?>> getLayers();

    @Accessor("layers")
    void setLayers(List<RenderLayer<?, ?>> layers);

}
