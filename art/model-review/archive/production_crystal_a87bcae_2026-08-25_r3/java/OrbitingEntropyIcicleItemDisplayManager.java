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

public class OrbitingEntropyIcicleItemDisplayManager {

  private static final OrbitingEntropyIcicleItemDisplayManager INSTANCE =
      new OrbitingEntropyIcicleItemDisplayManager();

  public static OrbitingEntropyIcicleItemDisplayManager getInstance() {
    return INSTANCE;
  }

  private final Map<UUID, List<OrbitingEntropyIcicleItemDisplayEntity>> activeDisplays =
      new ConcurrentHashMap<>();

  private OrbitingEntropyIcicleItemDisplayManager() {}

  public OrbitingEntropyIcicleItemDisplayEntity createRandomOrbitingItem(
      Player player, ServerLevel level, ItemStack itemStack, double radius, double speed) {
    OrbitingEntropyIcicleItemDisplayEntity display =
        new OrbitingEntropyIcicleItemDisplayEntity(
            EIDEntities.ORBITING_ENTROPY_ICICLE_ITEM_DISPLAY.get(), level);

    display.setDisplayItem(itemStack);
    display.setTargetPlayer(player);
    display.setRandomOrbit(radius, speed, level.random);

    // 设置一个初始位置（服务端可能需要）
    Vec3 startPos = player.position().add(0, -50, 0);
    display.setPos(startPos);

    level.addFreshEntity(display);
    registerDisplays(player.getUUID(), display);

    return display;
  }

  public void destroyAllForPlayer(UUID playerUUID) {
    List<OrbitingEntropyIcicleItemDisplayEntity> displays = activeDisplays.remove(playerUUID);
    if (displays != null) {
      displays.forEach(OrbitingEntropyIcicleItemDisplayEntity::discard);
    }
  }

  public List<OrbitingEntropyIcicleItemDisplayEntity> getDisplaysForPlayer(UUID playerUUID) {
    return activeDisplays.getOrDefault(playerUUID, new ArrayList<>());
  }

  private void registerDisplays(UUID playerUUID, OrbitingEntropyIcicleItemDisplayEntity display) {
    activeDisplays.computeIfAbsent(playerUUID, k -> new ArrayList<>()).add(display);
  }
}
