package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class OrbitingMirrorImageItemDisplayManager {

  private static final OrbitingMirrorImageItemDisplayManager INSTANCE =
      new OrbitingMirrorImageItemDisplayManager();

  public static OrbitingMirrorImageItemDisplayManager getInstance() {
    return INSTANCE;
  }

  private final Map<UUID, List<OrbitingMirrorImageItemDisplayEntity>> activeDisplays =
      new ConcurrentHashMap<>();

  private OrbitingMirrorImageItemDisplayManager() {}

  public OrbitingMirrorImageItemDisplayEntity createOrbitingItem(
      Player player,
      ServerLevel level,
      ItemStack itemStack,
      Vec3 startOffset,
      double radius,
      double speed) {
    OrbitingMirrorImageItemDisplayEntity display =
        new OrbitingMirrorImageItemDisplayEntity(
            EIDEntities.ORBITING_MIRROR_IMAGE_ITEM_DISPLAY.get(), level);

    display.setDisplayItem(itemStack);
    display.setTargetPlayer(player);
    display.setOrbit(new Vec3(0, 1, 0), startOffset, radius, speed);

    // 设置一个初始位置（服务端可能需要）
    Vec3 startPos = player.position().add(0, -50, 0);
    display.setPos(startPos);

    level.addFreshEntity(display);
    registerDisplays(player.getUUID(), display);

    return display;
  }

  public void destroyAllForPlayer(UUID playerUUID) {
    List<OrbitingMirrorImageItemDisplayEntity> displays = activeDisplays.remove(playerUUID);
    if (displays != null) {
      displays.forEach(OrbitingMirrorImageItemDisplayEntity::discard);
    }
  }

  public List<OrbitingMirrorImageItemDisplayEntity> getDisplaysForPlayer(UUID playerUUID) {
    return activeDisplays.getOrDefault(playerUUID, new ArrayList<>());
  }

  private void registerDisplays(UUID playerUUID, OrbitingMirrorImageItemDisplayEntity display) {
    activeDisplays.computeIfAbsent(playerUUID, k -> new ArrayList<>()).add(display);
  }
}
