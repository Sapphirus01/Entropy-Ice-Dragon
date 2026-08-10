package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class OrbitingEntropyOrderMissileItemDisplayManager {
  private static final OrbitingEntropyOrderMissileItemDisplayManager INSTANCE =
      new OrbitingEntropyOrderMissileItemDisplayManager();
  private static final double CLEANUP_SEARCH_RADIUS = 160.0;

  private final Map<UUID, Set<OrbitingEntropyOrderMissileItemDisplayEntity>> activeDisplays =
      new ConcurrentHashMap<>();

  private OrbitingEntropyOrderMissileItemDisplayManager() {}

  public static OrbitingEntropyOrderMissileItemDisplayManager getInstance() {
    return INSTANCE;
  }

  public OrbitingEntropyOrderMissileItemDisplayEntity createOrbitingItem(
      LivingEntity owner,
      EntropyOrderMissileEntity projectile,
      ServerLevel level,
      ItemStack itemStack,
      double speed,
      double startAngle,
      double time) {
    OrbitingEntropyOrderMissileItemDisplayEntity display =
        new OrbitingEntropyOrderMissileItemDisplayEntity(
            EIDEntities.ORBITING_ENTROPY_ORDER_MISSILE_ITEM_DISPLAY.get(), level);

    display.setDisplayItem(itemStack);
    display.setTargetOwner(owner);
    display.setTargetProjectile(projectile.getUUID());
    display.setOrbit(owner.getLookAngle(), speed, startAngle, Math.max(1.0, time));
    display.setPos(projectile.position());
    level.addFreshEntity(display);
    registerDisplay(projectile.getUUID(), display);
    return display;
  }

  public void destroyForProjectile(ServerLevel level, UUID projectileUuid, Vec3 center) {
    Set<OrbitingEntropyOrderMissileItemDisplayEntity> mapped =
        this.activeDisplays.remove(projectileUuid);
    if (mapped != null) {
      new ArrayList<>(mapped).forEach(OrbitingEntropyOrderMissileItemDisplayEntity::discard);
    }

    AABB searchArea = new AABB(center, center).inflate(CLEANUP_SEARCH_RADIUS);
    level
        .getEntitiesOfClass(
            OrbitingEntropyOrderMissileItemDisplayEntity.class,
            searchArea,
            display -> !display.isRemoved() && display.targetsProjectile(projectileUuid))
        .forEach(OrbitingEntropyOrderMissileItemDisplayEntity::discard);
  }

  void registerDisplay(UUID projectileUuid, OrbitingEntropyOrderMissileItemDisplayEntity display) {
    this.activeDisplays
        .computeIfAbsent(projectileUuid, ignored -> ConcurrentHashMap.newKeySet())
        .add(display);
  }

  void unregisterDisplay(
      UUID projectileUuid, OrbitingEntropyOrderMissileItemDisplayEntity display) {
    this.activeDisplays.computeIfPresent(
        projectileUuid,
        (ignored, displays) -> {
          displays.remove(display);
          return displays.isEmpty() ? null : displays;
        });
  }
}
