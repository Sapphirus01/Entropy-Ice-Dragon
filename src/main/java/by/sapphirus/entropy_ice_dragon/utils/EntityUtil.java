package by.sapphirus.entropy_ice_dragon.utils;

import java.util.Objects;
import lombok.experimental.UtilityClass;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

@UtilityClass
public final class EntityUtil {
  public static Boolean entityIsPlayer(Entity entity) {
    return Objects.nonNull(entity) && entity instanceof Player;
  }

  public static Boolean entityIsNotPlayer(Entity entity) {
    return !entityIsPlayer(entity);
  }

  public static Player getPlayerFromLivingEntity(LivingEntity livingEntity) {
    return (Player) livingEntity;
  }

  public static Boolean entityIsLivingEntity(Entity entity) {
    return Objects.nonNull(entity) && entity instanceof LivingEntity;
  }

  public static Boolean entityIsNotLivingEntity(Entity entity) {
    return !entityIsLivingEntity(entity);
  }
}
