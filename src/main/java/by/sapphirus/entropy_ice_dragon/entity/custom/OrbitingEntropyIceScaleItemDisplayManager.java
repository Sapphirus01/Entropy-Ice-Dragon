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

public class OrbitingEntropyIceScaleItemDisplayManager {
    // 单例模式
    private static final OrbitingEntropyIceScaleItemDisplayManager INSTANCE = new OrbitingEntropyIceScaleItemDisplayManager();
    public static OrbitingEntropyIceScaleItemDisplayManager getInstance() {
        return  INSTANCE;
    }

    private final Map<UUID, List<OrbitingEntropyIceScaleItemDisplayEntity>> activeDisplays = new ConcurrentHashMap<>();

    // 私有化构造方法以阻止实例化
    private OrbitingEntropyIceScaleItemDisplayManager() {}

    public OrbitingEntropyIceScaleItemDisplayEntity createOrbitingItem(Player player, ServerLevel level, ItemStack itemStack, double radius , double speed) {
        OrbitingEntropyIceScaleItemDisplayEntity display = new OrbitingEntropyIceScaleItemDisplayEntity(EIDEntities.ORBITING_ENTROPY_ICE_SCALE_ITEM_DISPLAY.get(), level);

        display.setDisplayItem(itemStack); // 这是被展示的物品
        display.setTargetPlayer(player);
        display.setOrbit(new Vec3(0, 1, 0), new Vec3(1, 0, 0), radius, speed);

        Vec3 startPos = player.position().add(display.getStartOffset().scale(radius));
        display.setPos(startPos.x, startPos.y + 1, startPos.z);
        level.addFreshEntity(display);
        registerDisplays(player.getUUID(), display);

        return display;
    }

    // 销毁指定玩家的旋转物品
    public void destroyAllForPlayer(UUID playerUUID) {
        List<OrbitingEntropyIceScaleItemDisplayEntity> displays = activeDisplays.remove(playerUUID);
        if (displays != null) {
            displays.forEach(OrbitingEntropyIceScaleItemDisplayEntity::discard);
        }
    }

    // 将玩家和展示实体绑定
    private void registerDisplays(UUID playerUUID, OrbitingEntropyIceScaleItemDisplayEntity display) {
        activeDisplays.computeIfAbsent(playerUUID, k -> new ArrayList<>()).add(display);
    }

}