package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class OrbitingEntropyOrderMissileItemDisplayManager {
    private static final OrbitingEntropyOrderMissileItemDisplayManager INSTANCE =
            new OrbitingEntropyOrderMissileItemDisplayManager();

    public static OrbitingEntropyOrderMissileItemDisplayManager getInstance() {
        return INSTANCE;
    }

    private final Map<UUID, List<OrbitingEntropyOrderMissileItemDisplayEntity>> activeDisplays =
            new ConcurrentHashMap<>();

    private OrbitingEntropyOrderMissileItemDisplayManager() {}

    public OrbitingEntropyOrderMissileItemDisplayEntity createOrbitingItem(
            Player player, ServerLevel level, ItemStack itemStack, UUID uuid, double speed, double startAngle, double time) {
        OrbitingEntropyOrderMissileItemDisplayEntity display =
                new OrbitingEntropyOrderMissileItemDisplayEntity(
                        EIDEntities.ORBITING_ENTROPY_ORDER_MISSILE_ITEM_DISPLAY.get(), level);

        display.setDisplayItem(itemStack);
        display.setTargetPlayer(player);
        display.setTargetProjectile(uuid);
        display.setOrbit(player.getLookAngle(), speed, startAngle, time);

        // 设置一个初始位置（服务端可能需要）
        Vec3 startPos = player.position().add(0, -40, 0);
        display.setPos(startPos);

        level.addFreshEntity(display);
        registerDisplays(player.getUUID(), display);

        return display;
    }

    public void destroyAllForPlayer(UUID playerUUID) {
        List<OrbitingEntropyOrderMissileItemDisplayEntity> displays = activeDisplays.remove(playerUUID);
        if (displays != null) {
            displays.forEach(OrbitingEntropyOrderMissileItemDisplayEntity::discard);
        }
    }

    public List<OrbitingEntropyOrderMissileItemDisplayEntity> getDisplaysForPlayer(UUID playerUUID) {
        return activeDisplays.getOrDefault(playerUUID, new ArrayList<>());
    }

    private void registerDisplays(UUID playerUUID, OrbitingEntropyOrderMissileItemDisplayEntity display) {
        activeDisplays.computeIfAbsent(playerUUID, k -> new ArrayList<>()).add(display);
    }
}
