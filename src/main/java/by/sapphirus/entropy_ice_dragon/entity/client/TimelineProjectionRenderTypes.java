package by.sapphirus.entropy_ice_dragon.entity.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Timeline bodies must contribute depth before translucent terrain is composited. */
final class TimelineProjectionRenderTypes {
  private static final Function<ResourceLocation, RenderType> TYPES =
      Util.memoize(
          texture ->
              RenderType.create(
                  "entropy_ice_timeline_projection",
                  DefaultVertexFormat.NEW_ENTITY,
                  VertexFormat.Mode.QUADS,
                  1536,
                  true,
                  true,
                  RenderType.CompositeState.builder()
                      .setShaderState(
                          RenderStateShard.RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                      .setTextureState(
                          new RenderStateShard.TextureStateShard(texture, false, false))
                      .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                      .setCullState(RenderStateShard.NO_CULL)
                      .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                      .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                      .setOverlayState(RenderStateShard.OVERLAY)
                      // Fabulous composites this target's color and depth separately from
                      // water/ice.
                      .setOutputState(RenderStateShard.ITEM_ENTITY_TARGET)
                      .createCompositeState(false)));

  private TimelineProjectionRenderTypes() {}

  static RenderType translucentEmissive(ResourceLocation texture) {
    return TYPES.apply(texture);
  }
}
