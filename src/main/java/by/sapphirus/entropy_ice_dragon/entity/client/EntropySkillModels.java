package by.sapphirus.entropy_ice_dragon.entity.client;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Rigid skill parts share the same resource-reload-safe renderer and authored centre. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropySkillModels {
  private EntropySkillModels() {}

  public enum Part {
    CHAOS_VANE("entity/entropy_chaos_vane"),
    EXILE_CORNER("entity/entropy_exile_corner"),
    TIMELINE_CORE("entity/entropy_timeline_core"),
    TIMELINE_PRONG("entity/entropy_timeline_prong"),
    AVATAR_CRACK("entity/entropy_avatar_crack"),
    ICICLE("entity/entropy_icicle"),
    CHAOS_ICICLE("entity/entropy_chaos_icicle"),
    FRAGMENT("item/entropy_order_fragment"),
    OPAL_SCALE("item/entropy_ice_scale_opal"),
    ASTRAL_SCALE("item/entropy_ice_scale_astral");

    private final ModelResourceLocation location;

    Part(String path) {
      location = ModelResourceLocation.standalone(Entropy_ice_dragon.addonId(path));
    }
  }

  @SubscribeEvent
  public static void registerModels(ModelEvent.RegisterAdditional event) {
    // Projectiles/fragments are already registered by EntropyProjectileModels.
    event.register(Part.CHAOS_VANE.location);
    event.register(Part.EXILE_CORNER.location);
    event.register(Part.TIMELINE_CORE.location);
    event.register(Part.TIMELINE_PRONG.location);
    event.register(Part.AVATAR_CRACK.location);
    event.register(Part.OPAL_SCALE.location);
    event.register(Part.ASTRAL_SCALE.location);
  }

  public static void render(Part part, PoseStack poses, MultiBufferSource buffer, int packedLight) {
    Minecraft minecraft = Minecraft.getInstance();
    EntropyProjectileModels.render(
        minecraft.getItemRenderer(),
        minecraft.getModelManager(),
        part.location,
        poses,
        buffer,
        packedLight);
  }
}
