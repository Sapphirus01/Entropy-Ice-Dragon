package by.sapphirus.entropy_ice_dragon.item.custom;

import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyIceProjectileEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class EntropyIceProjectileItem extends Item{
    public EntropyIceProjectileItem(Properties properties) {
        super(properties);
    }

    // 使用物品时的逻辑
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedhand) {
        ItemStack itemStack = player.getItemInHand(usedhand);
        level.playSound(null, player.getX(),player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL, 0.5f, 0.4f / (level.getRandom().nextFloat() * 0.4f * 0.8f));
        if (!level.isClientSide) {
            spawnRandomProjectile(level, player, 3);

            player.awardStat(Stats.ITEM_USED.get(this));
        }

        if (!player.getAbilities().instabuild) {
            itemStack.shrink(1);
        }

        return InteractionResultHolder.sidedSuccess(itemStack, level.isClientSide());
    }

    // 随机生成弹射物方法
    private void spawnRandomProjectile(Level level, Player player, int count) {
        // 扇形角度和半径
        float fanAngel = 120f;
        float radius = 4f;

        // 获取玩家的看向方向
        Vec3 lookAngle = player.getLookAngle();
        double baseYaw = Math.atan2(lookAngle.x, lookAngle.z); // 转换为弧度

        // 计算扇形范围
        double minAngle = baseYaw - Math.toRadians(fanAngel / 2);
        double maxAngle = baseYaw + Math.toRadians(fanAngel / 2);

        for (int i = 0; i < count; i++) {
            // 在扇形角度范围内随机
            double randomAngle = minAngle + (ThreadLocalRandom.current().nextDouble() * (maxAngle - minAngle));

            // 在半径范围内随机
            double randomRadius = radius * ThreadLocalRandom.current().nextDouble();

            double offsetX = Math.sin(randomAngle) * randomRadius;
            double offsetZ = Math.cos(randomAngle) * randomRadius;

            // 高度可以随机微调
            double randomYOffset = ThreadLocalRandom.current().nextDouble() - 0.5; // ±0.5格的高度变化

            double spawnX = player.getX() + offsetX;
            double spawnY = player.getY() + player.getEyeHeight() + randomYOffset;
            double spawnZ = player.getZ() + offsetZ;

            // 生成
            EntropyIceProjectileEntity projectile =
                    new EntropyIceProjectileEntity(player, level, spawnX, spawnY,spawnZ);
            level.addFreshEntity(projectile);
        }
    }
}
