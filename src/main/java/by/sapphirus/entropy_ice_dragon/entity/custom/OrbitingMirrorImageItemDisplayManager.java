package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyIceTimelineState;
import by.sapphirus.entropy_ice_dragon.attachment.TimelineProjectionState;
import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Runtime index for timeline display entities; the player attachment remains the state source. */
public final class OrbitingMirrorImageItemDisplayManager {
  private static final OrbitingMirrorImageItemDisplayManager INSTANCE =
      new OrbitingMirrorImageItemDisplayManager();

  private final Map<UUID, Map<Integer, OrbitingMirrorImageItemDisplayEntity>> activeDisplays =
      new ConcurrentHashMap<>();

  private OrbitingMirrorImageItemDisplayManager() {}

  public static OrbitingMirrorImageItemDisplayManager getInstance() {
    return INSTANCE;
  }

  /** Makes the no-save entity set exactly match the authoritative surviving projections. */
  public boolean reconcile(ServerPlayer player, EntropyIceTimelineState state) {
    if (!EntropyIceTimelineState.isValid(state)
        || state.phase() == EntropyIceTimelineState.Phase.ESCAPING) {
      destroyAllForPlayer(player.getUUID());
      return false;
    }

    UUID playerId = player.getUUID();
    ServerLevel level = player.serverLevel();
    Map<Integer, OrbitingMirrorImageItemDisplayEntity> displays =
        this.activeDisplays.computeIfAbsent(playerId, ignored -> new ConcurrentHashMap<>());
    Set<Integer> expectedIndices = new HashSet<>();
    boolean complete = true;

    for (TimelineProjectionState projection : state.projections()) {
      int projectionIndex = projection.projectionIndex();
      expectedIndices.add(projectionIndex);
      OrbitingMirrorImageItemDisplayEntity display = displays.get(projectionIndex);
      if (display == null || display.isRemoved() || display.level() != level) {
        if (display != null && !display.isRemoved()) {
          display.discard();
        }
        display = create(player, level, projection, state.highEntropy());
        if (display == null) {
          displays.remove(projectionIndex);
          complete = false;
          continue;
        }
        displays.put(projectionIndex, display);
      }

      display.configure(
          playerId, projectionIndex, state.highEntropy(), projection.relativePosition());
      Vec3 position = player.position().add(projection.relativePosition());
      display.setPos(position.x, position.y, position.z);
      display.setYRot(player.getYRot());
      display.setXRot(player.getXRot());
      display.setDeltaMovement(Vec3.ZERO);
    }

    List<Integer> staleIndices =
        displays.keySet().stream().filter(index -> !expectedIndices.contains(index)).toList();
    for (Integer staleIndex : staleIndices) {
      OrbitingMirrorImageItemDisplayEntity stale = displays.remove(staleIndex);
      if (stale != null) {
        stale.discard();
      }
    }
    if (displays.isEmpty()) {
      this.activeDisplays.remove(playerId, displays);
    }
    return complete && displays.size() == state.remainingProjectionCount();
  }

  public Vec3 destroyProjection(ServerPlayer player, int projectionIndex) {
    Map<Integer, OrbitingMirrorImageItemDisplayEntity> displays =
        this.activeDisplays.get(player.getUUID());
    if (displays == null) {
      return null;
    }
    OrbitingMirrorImageItemDisplayEntity display = displays.remove(projectionIndex);
    if (displays.isEmpty()) {
      this.activeDisplays.remove(player.getUUID(), displays);
    }
    if (display == null) {
      return null;
    }
    Vec3 position = display.position();
    display.discard();
    return position;
  }

  /** Returns a current same-dimension server entity position, never a client-computed mirror. */
  public Vec3 getProjectionPosition(ServerPlayer player, int projectionIndex) {
    Map<Integer, OrbitingMirrorImageItemDisplayEntity> displays =
        this.activeDisplays.get(player.getUUID());
    OrbitingMirrorImageItemDisplayEntity display =
        displays == null ? null : displays.get(projectionIndex);
    if (display == null
        || display.isRemoved()
        || display.level() != player.serverLevel()
        || display.ownerUuid().filter(player.getUUID()::equals).isEmpty()
        || display.projectionIndex() != projectionIndex) {
      return null;
    }
    return display.position();
  }

  public void destroyAllForPlayer(UUID playerUuid) {
    Map<Integer, OrbitingMirrorImageItemDisplayEntity> displays =
        this.activeDisplays.remove(playerUuid);
    if (displays != null) {
      displays.values().forEach(OrbitingMirrorImageItemDisplayEntity::discard);
    }
  }

  public List<OrbitingMirrorImageItemDisplayEntity> getDisplaysForPlayer(UUID playerUuid) {
    Map<Integer, OrbitingMirrorImageItemDisplayEntity> displays =
        this.activeDisplays.get(playerUuid);
    return displays == null ? List.of() : List.copyOf(new ArrayList<>(displays.values()));
  }

  private OrbitingMirrorImageItemDisplayEntity create(
      ServerPlayer player,
      ServerLevel level,
      TimelineProjectionState projection,
      boolean highEntropy) {
    OrbitingMirrorImageItemDisplayEntity display =
        new OrbitingMirrorImageItemDisplayEntity(
            EIDEntities.ORBITING_MIRROR_IMAGE_ITEM_DISPLAY.get(), level);
    display.setDisplayItem(EIDItems.ENTROPY_ICICLE.get().getDefaultInstance());
    display.configure(
        player.getUUID(), projection.projectionIndex(), highEntropy, projection.relativePosition());
    Vec3 position = player.position().add(projection.relativePosition());
    display.setPos(position.x, position.y, position.z);
    display.setYRot(player.getYRot());
    display.setXRot(player.getXRot());
    return level.addFreshEntity(display) ? display : null;
  }
}
