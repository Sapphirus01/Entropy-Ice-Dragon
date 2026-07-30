package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.mixin.AbstractFurnaceBlockEntityAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class EntropyTimeEffect extends MobEffect {
  public EntropyTimeEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    modifyFurnacesInCone((Player) livingEntity, 4, 60, amplifier);
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }

  public List<BlockPos> findFurnacesInCone(
      Player player, double maxDistance, double coneAngleDegrees) {
    List<BlockPos> furnacePositions = new ArrayList<>();
    Level level = player.level();
    Vec3 eyePos = player.getEyePosition();
    Vec3 viewVec = player.getLookAngle(); // 直接获取视线方向
    double halfAngleRad = Math.toRadians(coneAngleDegrees / 2.0);
    double cosHalfAngle = Math.cos(halfAngleRad);

    // 创建包围盒：一个包含整个锥形的长方体
    Vec3 endPos = eyePos.add(viewVec.scale(maxDistance));
    AABB boundingBox = new AABB(eyePos, endPos).inflate(maxDistance * Math.sin(halfAngleRad));

    // 遍历包围盒内的所有方块
    BlockPos.betweenClosed(
            BlockPos.containing(boundingBox.minX, boundingBox.minY, boundingBox.minZ),
            BlockPos.containing(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ))
        .forEach(
            pos -> {
              // 精确锥形判断
              Vec3 blockCenter = Vec3.atCenterOf(pos);
              Vec3 toBlock = blockCenter.subtract(eyePos);
              double distance = toBlock.length();

              if (distance > 0 && distance <= maxDistance) {
                double dotProduct = viewVec.dot(toBlock.scale(1.0 / distance)); // 归一化后的点积
                if (dotProduct >= cosHalfAngle) {
                  // 检查是否为熔炉
                  BlockEntity be = level.getBlockEntity(pos);
                  if (be instanceof AbstractFurnaceBlockEntity) {
                    furnacePositions.add(pos.immutable());
                  }
                }
              }
            });

    return furnacePositions;
  }

  public void modifyFurnacesInCone(
      Player player, double maxDistance, double coneAngleDegrees, int amplifier) {
    // 获取锥形范围内的熔炉坐标列表（使用之前的 findFurnacesInCone 方法）
    List<BlockPos> furnacePositions = findFurnacesInCone(player, maxDistance, coneAngleDegrees);
    Level level = player.level();

    // 遍历每个熔炉坐标
    for (BlockPos pos : furnacePositions) {
      BlockEntity blockEntity = level.getBlockEntity(pos);

      // 安全地转换为抽象熔炉类型
      if (blockEntity instanceof AbstractFurnaceBlockEntity furnace) {
        // 通过公开的 ContainerData 接口获取数据，而不是直接访问 protected 的 dataAccess 字段
        ContainerData containerData =
            ((AbstractFurnaceBlockEntityAccessor) furnace)
                .getDataAccess(); // AbstractFurnaceBlockEntity 本身就是 ContainerData

        // 熔炉输入槽
        ItemStack inputItem = furnace.getItem(0);

        if (containerData.get(0) <= 0 || inputItem.isEmpty()) {
          return;
        }

        int currentProgress = containerData.get(2); // 获取目前进度
        int totalTime = containerData.get(3); // 获取总时间
        if (totalTime - currentProgress > 10) {
          containerData.set(2, currentProgress + 1 + 2 * amplifier);
        } else if (totalTime - currentProgress > 5) {
          containerData.set(2, currentProgress + 1 + amplifier);
        }

        // 标记已更改并同步客户端
        furnace.setChanged();
        level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), 3);
      }
    }
  }
}
