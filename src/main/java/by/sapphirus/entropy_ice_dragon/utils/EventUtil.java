package by.sapphirus.entropy_ice_dragon.utils;

import java.util.Objects;
import lombok.experimental.UtilityClass;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityEvent;

@UtilityClass
public final class EventUtil {
  public static boolean entityEventHasPlayer(EntityEvent event) {
    return Objects.nonNull(event) && EntityUtil.entityIsPlayer(event.getEntity());
  }

  public static boolean entityEvenNotHasPlayer(EntityEvent event) {
    return !entityEventHasPlayer(event);
  }

  public static Player getPlayerFromEntityEvent(EntityEvent event) {
    return (Player) event.getEntity();
  }

  public static boolean entityEventHasLivingEvent(EntityEvent event) {
    return Objects.nonNull(event) && EntityUtil.entityIsLivingEntity(event.getEntity());
  }

  public static boolean entityEvenNotHasLivingEvent(EntityEvent event) {
    return !entityEventHasLivingEvent(event);
  }
}
