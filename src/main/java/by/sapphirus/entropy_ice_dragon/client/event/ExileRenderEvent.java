package by.sapphirus.entropy_ice_dragon.client.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.util.TriState;

/** Client-only projection of the already-synchronized exile effect into renderer cancellation. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class ExileRenderEvent {
  private ExileRenderEvent() {}

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
    if (isExiled(event.getEntity())) {
      // Projection entities replace both the vanilla player body and Dragon Survival's dragon.
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
    if (!isExiled(event.getEntity())) {
      return;
    }
    // Independent projection entities draw the three biological silhouettes. Suppress only the
    // original body, equipment, eyes, held items, and every other ordinary layer here.
    event.setCanceled(true);
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onRenderNameTag(RenderNameTagEvent event) {
    if (event.getEntity() instanceof LivingEntity livingEntity && isExiled(livingEntity)) {
      event.setCanRender(TriState.FALSE);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onRenderHand(RenderHandEvent event) {
    if (isExiled(Minecraft.getInstance().player)) {
      event.setCanceled(true);
    }
  }

  private static boolean isExiled(LivingEntity entity) {
    return entity != null && entity.hasEffect(EIDEffects.EXILE_EFFECT);
  }
}
