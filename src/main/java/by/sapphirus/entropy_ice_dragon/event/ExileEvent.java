package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Common interaction, collision, and attributed-sound boundary for entities in exile. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class ExileEvent {
  private ExileEvent() {}

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onIncomingDamage(LivingIncomingDamageEvent event) {
    if (!event.getEntity().level().isClientSide
        && ExileService.shouldCancelDamage(event.getEntity(), event.getSource())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onAttack(AttackEntityEvent event) {
    if (isExiled(event.getEntity()) || isExiled(event.getTarget())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onProjectileImpact(ProjectileImpactEvent event) {
    boolean hitExiledEntity =
        event.getRayTraceResult() instanceof EntityHitResult hitResult
            && isExiled(hitResult.getEntity());
    if (isExiled(event.getProjectile().getOwner()) || hitExiledEntity) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onEntitySize(EntityEvent.Size event) {
    Entity entity = event.getEntity();
    if (entity.isAddedToLevel() && !(entity instanceof Player) && isExiled(entity)) {
      EntityDimensions current = event.getNewSize();
      event.setNewSize(EntityDimensions.fixed(0.0F, 0.0F).withEyeHeight(current.eyeHeight()));
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onSoundAtEntity(PlayLevelSoundEvent.AtEntity event) {
    if (isExiled(event.getEntity())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
    if (isExiled(event.getEntity())) {
      event.setCancellationResult(InteractionResult.FAIL);
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
    if (isExiled(event.getEntity())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
    if (isExiled(event.getEntity())) {
      event.setCancellationResult(InteractionResult.FAIL);
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
    if (isExiled(event.getEntity()) || isExiled(event.getTarget())) {
      event.setCancellationResult(InteractionResult.FAIL);
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
    if (isExiled(event.getEntity()) || isExiled(event.getTarget())) {
      event.setCancellationResult(InteractionResult.FAIL);
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onBreakBlock(BlockEvent.BreakEvent event) {
    if (isExiled(event.getPlayer())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onPlaceBlock(BlockEvent.EntityPlaceEvent event) {
    if (isExiled(event.getEntity())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onPickupItem(ItemEntityPickupEvent.Pre event) {
    if (isExiled(event.getPlayer())) {
      event.setCanPickup(TriState.FALSE);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onStartUsingItem(LivingEntityUseItemEvent.Start event) {
    if (isExiled(event.getEntity())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onTickUsingItem(LivingEntityUseItemEvent.Tick event) {
    if (isExiled(event.getEntity())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onStopUsingItem(LivingEntityUseItemEvent.Stop event) {
    if (isExiled(event.getEntity())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onChangeTarget(LivingChangeTargetEvent event) {
    LivingEntity newTarget = event.getNewAboutToBeSetTarget();
    if (isExiled(event.getEntity()) || isExiled(newTarget)) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
    if (isExiled(event.getEntity()) || isExiled(event.getLookingEntity())) {
      event.modifyVisibility(0.0);
    }
  }

  private static boolean isExiled(Entity entity) {
    return entity instanceof LivingEntity livingEntity && ExileService.isExiled(livingEntity);
  }
}
