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

public class OrbitingEntropyIceScaleItemDisplayManager {

  private static final OrbitingEntropyIceScaleItemDisplayManager INSTANCE =
      new OrbitingEntropyIceScaleItemDisplayManager();

  public static OrbitingEntropyIceScaleItemDisplayManager getInstance() {
    return INSTANCE;
  }

  private final Map<UUID, List<OrbitingEntropyIceScaleItemDisplayEntity>> activeDisplays =
      new ConcurrentHashMap<>();

  private OrbitingEntropyIceScaleItemDisplayManager() {}

  public OrbitingEntropyIceScaleItemDisplayEntity createOrbitingItem(
      Player player,
      ServerLevel level,
      ItemStack itemStack,
      Vec3 startOffset,
      double radius,
      double speed,
      double YOffset) {
    OrbitingEntropyIceScaleItemDisplayEntity display =
        new OrbitingEntropyIceScaleItemDisplayEntity(
            EIDEntities.ORBITING_ENTROPY_ICE_SCALE_ITEM_DISPLAY.get(), level);

    display.setDisplayItem(itemStack);
    display.setTargetPlayer(player);
    display.setOrbit(new Vec3(0, 1, 0), startOffset, radius, speed, YOffset);

    // 设置一个初始位置（服务端可能需要）
    Vec3 startPos = player.position().add(0, -50, 0);
    display.setPos(startPos);

    level.addFreshEntity(display);
    registerDisplays(player.getUUID(), display);

    return display;
  }

  public void destroyAllForPlayer(UUID playerUUID) {
    List<OrbitingEntropyIceScaleItemDisplayEntity> displays = activeDisplays.remove(playerUUID);
    if (displays != null) {
      displays.forEach(OrbitingEntropyIceScaleItemDisplayEntity::discard);
    }
  }

  public List<OrbitingEntropyIceScaleItemDisplayEntity> getDisplaysForPlayer(UUID playerUUID) {
    return activeDisplays.getOrDefault(playerUUID, new ArrayList<>());
  }

  private void registerDisplays(UUID playerUUID, OrbitingEntropyIceScaleItemDisplayEntity display) {
    activeDisplays.computeIfAbsent(playerUUID, k -> new ArrayList<>()).add(display);
  }
}
