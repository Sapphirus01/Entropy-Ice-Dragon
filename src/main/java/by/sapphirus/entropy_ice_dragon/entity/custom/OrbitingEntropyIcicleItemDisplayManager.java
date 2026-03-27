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

public class OrbitingEntropyIcicleItemDisplayManager {
    // 单例模式
    private static final OrbitingEntropyIcicleItemDisplayManager INSTANCE = new OrbitingEntropyIcicleItemDisplayManager();
    public static OrbitingEntropyIcicleItemDisplayManager getInstance() {
        return  INSTANCE;
    }

    private final Map<UUID, List<OrbitingEntropyIcicleItemDisplayEntity>> activeDisplays = new ConcurrentHashMap<>();

    // 私有化构造方法以阻止实例化
    private OrbitingEntropyIcicleItemDisplayManager() {}

    // 创建随机轴的旋转物品
    public OrbitingEntropyIcicleItemDisplayEntity createRandomOrbitingItem(Player player, ServerLevel level, ItemStack itemStack, double radius , double speed) {
        OrbitingEntropyIcicleItemDisplayEntity display = new OrbitingEntropyIcicleItemDisplayEntity(EIDEntities.ORBITING_ENTROPY_ICICLE_ITEM_DISPLAY.get(), level);

        display.setDisplayItem(itemStack); // 这是被展示的物品
        display.setTargetPlayer(player);
        display.setRandomOrbit(radius, speed, level.random);

        Vec3 startPos = player.position().add(display.getStartOffset().scale(radius));
        display.setPos(startPos.x, startPos.y + 1, startPos.z);
        level.addFreshEntity(display);
        registerDisplays(player.getUUID(), display);

        return display;
    }

    // 销毁指定玩家的旋转物品
    public void destroyAllForPlayer(UUID playerUUID) {
        List<OrbitingEntropyIcicleItemDisplayEntity> displays = activeDisplays.remove(playerUUID);
        if (displays != null) {
            displays.forEach(OrbitingEntropyIcicleItemDisplayEntity::discard);
        }
    }

    // 将玩家和展示实体绑定
    private void registerDisplays(UUID playerUUID, OrbitingEntropyIcicleItemDisplayEntity display) {
        activeDisplays.computeIfAbsent(playerUUID, k -> new ArrayList<>()).add(display);
    }

}
