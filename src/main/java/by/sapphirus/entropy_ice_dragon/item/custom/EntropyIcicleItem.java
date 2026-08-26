package by.sapphirus.entropy_ice_dragon.item.custom;

import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIcicleEntity.GameplaySource;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EntropyIcicleItem extends Item {
  private static final double REFERENCE_SPAWN_RADIUS = 6.0;

  private final GameplaySource gameplaySource;
  private final int minimumProjectiles;
  private final int maximumProjectiles;

  public EntropyIcicleItem(
      Properties properties,
      GameplaySource gameplaySource,
      int minimumProjectiles,
      int maximumProjectiles) {
    super(properties);
    if (minimumProjectiles <= 0 || maximumProjectiles < minimumProjectiles) {
      throw new IllegalArgumentException("Invalid entropy icicle volley bounds");
    }
    this.gameplaySource = gameplaySource;
    this.minimumProjectiles = minimumProjectiles;
    this.maximumProjectiles = maximumProjectiles;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
      Level level, Player player, InteractionHand usedHand) {
    ItemStack itemStack = player.getItemInHand(usedHand);
    if (!(level instanceof ServerLevel serverLevel)) {
      return InteractionResultHolder.sidedSuccess(itemStack, true);
    }

    int spawned = spawnRandomProjectiles(serverLevel, player);
    if (spawned <= 0) {
      return InteractionResultHolder.fail(itemStack);
    }

    if (!player.hasInfiniteMaterials()) {
      itemStack.shrink(1);
    }
    player.awardStat(Stats.ITEM_USED.get(this));
    return InteractionResultHolder.sidedSuccess(itemStack, false);
  }

  private int spawnRandomProjectiles(ServerLevel level, Player player) {
    int count =
        this.minimumProjectiles
            + level.getRandom().nextInt(this.maximumProjectiles - this.minimumProjectiles + 1);
    float fanAngle = 180.0F;
    Vec3 placementDirection = player.getLookAngle();
    double baseYaw = Math.atan2(placementDirection.x, placementDirection.z);
    double minimumAngle = baseYaw - Math.toRadians(fanAngle / 2.0F);
    double maximumAngle = baseYaw + Math.toRadians(fanAngle / 2.0F);
    int spawned = 0;

    for (int index = 0; index < count; index++) {
      double randomAngle =
          minimumAngle + level.getRandom().nextDouble() * (maximumAngle - minimumAngle);
      double randomRadius =
          DragonVisualScale.sampleIcicleSpawnRadius(
              player, REFERENCE_SPAWN_RADIUS, level.getRandom().nextDouble());
      double spawnX = player.getX() + Math.sin(randomAngle) * randomRadius;
      double spawnY = player.getY() + player.getEyeHeight() + level.getRandom().nextDouble() - 0.5;
      double spawnZ = player.getZ() + Math.cos(randomAngle) * randomRadius;

      if (EntropyIcicleEntity.spawn(
          level, player, new Vec3(spawnX, spawnY, spawnZ), this.gameplaySource)) {
        spawned++;
      }
    }
    return spawned;
  }
}
