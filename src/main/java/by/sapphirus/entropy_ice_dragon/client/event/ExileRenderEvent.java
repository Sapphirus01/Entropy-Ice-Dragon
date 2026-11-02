package by.sapphirus.entropy_ice_dragon.client.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyLivingProjectionEntity;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.util.TriState;

/** Client-only renderer cancellation driven by the independently tracked exile projections. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class ExileRenderEvent {
  private static final Map<LivingEntity, Boolean> FRAME_VISIBILITY = new IdentityHashMap<>();

  private ExileRenderEvent() {}

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onRenderFrame(RenderFrameEvent.Pre event) {
    // Player, body, name-tag and hand passes can ask about the same entity in one frame.
    // Recheck next frame so projection spawn/removal cannot leave a stale visibility decision.
    FRAME_VISIBILITY.clear();
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
    if (hasExileProjection(event.getEntity())) {
      // Projection entities replace both the vanilla player body and Dragon Survival's dragon.
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
    if (!hasExileProjection(event.getEntity())) {
      return;
    }
    // Independent projection entities draw the three biological silhouettes. Suppress only the
    // original body, equipment, eyes, held items, and every other ordinary layer here.
    event.setCanceled(true);
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onRenderNameTag(RenderNameTagEvent event) {
    if (event.getEntity() instanceof LivingEntity livingEntity
        && hasExileProjection(livingEntity)) {
      event.setCanRender(TriState.FALSE);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onRenderHand(RenderHandEvent event) {
    if (hasExileProjection(Minecraft.getInstance().player)) {
      event.setCanceled(true);
    }
  }

  private static boolean hasExileProjection(LivingEntity entity) {
    if (entity == null || !entity.isAddedToLevel() || entity.isRemoved()) {
      return false;
    }
    return FRAME_VISIBILITY.computeIfAbsent(entity, ExileRenderEvent::findExileProjection);
  }

  private static boolean findExileProjection(LivingEntity entity) {
    return !entity
        .level()
        .getEntitiesOfClass(
            EntropyLivingProjectionEntity.class,
            entity.getBoundingBox().inflate(4.0),
            projection ->
                !projection.isRemoved() && projection.isExileProjectionFor(entity.getUUID()))
        .isEmpty();
  }
}
