package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.service.EntropyReverseScaleService;
import by.sapphirus.entropy_ice_dragon.service.ExileService;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;

/** Idempotent lifecycle coordinator for the derived entropy-scale visuals. */
public final class OrbitingEntropyIceScaleItemDisplayManager {
  private static final OrbitingEntropyIceScaleItemDisplayManager INSTANCE =
      new OrbitingEntropyIceScaleItemDisplayManager();
  private static final double RADIUS = 3.2;
  private static final double SPEED = 0.15;
  private static final double HEIGHT_RAISE_FRACTION = 0.3;

  public static OrbitingEntropyIceScaleItemDisplayManager getInstance() {
    return INSTANCE;
  }

  private OrbitingEntropyIceScaleItemDisplayManager() {}

  public void reconcile(ServerPlayer player, int amplifier) {
    if (!EntropyReverseScaleService.isAnchored(player) || ExileService.isExiled(player)) {
      destroy(player);
      return;
    }

    int desiredCount = Math.clamp(amplifier, 0, 3) + 1;
    MinecraftServer server = player.getServer();
    if (server == null) {
      return;
    }

    for (ServerLevel level : server.getAllLevels()) {
      if (level != player.serverLevel()) {
        findDisplays(level, player.getUUID())
            .forEach(OrbitingEntropyIceScaleItemDisplayEntity::discard);
      }
    }

    List<OrbitingEntropyIceScaleItemDisplayEntity> displays =
        findDisplays(player.serverLevel(), player.getUUID());
    displays.sort(Comparator.comparingInt(Entity::getId));
    displays.removeIf(
        display -> {
          if (display.isRemoved() || display.isReturning()) {
            display.discard();
            return true;
          }
          return false;
        });

    while (displays.size() > desiredCount) {
      displays.remove(displays.size() - 1).discard();
    }
    while (displays.size() < desiredCount) {
      displays.add(create(player, displays.size(), desiredCount));
    }

    for (int index = 0; index < displays.size(); index++) {
      configure(displays.get(index), player, index, desiredCount);
    }
  }

  public void beginReturn(ServerPlayer player) {
    forEachDisplay(player, OrbitingEntropyIceScaleItemDisplayEntity::beginReturn);
  }

  public void destroy(ServerPlayer player) {
    forEachDisplay(player, OrbitingEntropyIceScaleItemDisplayEntity::discard);
  }

  public List<OrbitingEntropyIceScaleItemDisplayEntity> getDisplaysForPlayer(ServerPlayer player) {
    return List.copyOf(findDisplays(player.serverLevel(), player.getUUID()));
  }

  private OrbitingEntropyIceScaleItemDisplayEntity create(
      ServerPlayer player, int index, int count) {
    OrbitingEntropyIceScaleItemDisplayEntity display =
        new OrbitingEntropyIceScaleItemDisplayEntity(
            EIDEntities.ORBITING_ENTROPY_ICE_SCALE_ITEM_DISPLAY.get(), player.serverLevel());
    configure(display, player, index, count);
    Vec3 startOffset = startOffset(index, count).scale(0.25);
    Vec3 startPosition = orbitCenter(player).add(startOffset);
    display.setPos(startPosition);
    player.serverLevel().addFreshEntity(display);
    return display;
  }

  private void configure(
      OrbitingEntropyIceScaleItemDisplayEntity display, ServerPlayer player, int index, int count) {
    double angleStep = Math.PI * 2.0 / count;
    ItemStack scaleItem = EIDItems.ENTROPY_ICICLE.get().getDefaultInstance();
    scaleItem.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));
    display.setDisplayItem(scaleItem);
    display.setTargetPlayer(player);
    display.setOrbit(
        new Vec3(0.0, 1.0, 0.0),
        startOffset(index, count),
        RADIUS * DragonVisualScale.reverseScaleOrbitRadiusMultiplier(player),
        SPEED,
        angleStep * 0.7 * (index + 1));
  }

  private static Vec3 startOffset(int index, int count) {
    double angle = Math.PI * 2.0 * (index + 1) / count;
    return new Vec3(Math.sin(angle), 0.0, Math.cos(angle)).normalize();
  }

  public static Vec3 orbitCenter(Player player) {
    double verticalOffset =
        (player.getEyeHeight() * 0.75 + player.getBbHeight() * HEIGHT_RAISE_FRACTION)
            * DragonVisualScale.reverseScaleCenterHeightMultiplier(player);
    return player.position().add(0.0, verticalOffset, 0.0);
  }

  private static List<OrbitingEntropyIceScaleItemDisplayEntity> findDisplays(
      ServerLevel level, UUID playerId) {
    List<OrbitingEntropyIceScaleItemDisplayEntity> displays = new ArrayList<>();
    for (Entity entity : level.getAllEntities()) {
      if (entity instanceof OrbitingEntropyIceScaleItemDisplayEntity display
          && playerId.equals(display.getTargetPlayerUUID())) {
        displays.add(display);
      }
    }
    return displays;
  }

  private static void forEachDisplay(
      ServerPlayer player,
      java.util.function.Consumer<OrbitingEntropyIceScaleItemDisplayEntity> action) {
    MinecraftServer server = player.getServer();
    if (server == null) {
      return;
    }
    for (ServerLevel level : server.getAllLevels()) {
      List<OrbitingEntropyIceScaleItemDisplayEntity> displays =
          findDisplays(level, player.getUUID());
      displays.forEach(action);
    }
  }
}
