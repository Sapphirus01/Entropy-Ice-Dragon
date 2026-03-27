package by.sapphirus.entropy_ice_dragon.entity.custom;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class OrbitingEntropyIcicleItemDisplayEntity extends Display.ItemDisplay {

    private UUID targetPlayerUUID; // 跟随的玩家UUID
    private Vec3 center; // 旋转中心
    private Vec3 axis; // 旋转轴
    private Vec3 startOffset; // 起始方向
    private double angle;
    private double radius;
    private double speed;


    public OrbitingEntropyIcicleItemDisplayEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide && this.targetPlayerUUID != null) {
            // 获取目标玩家，倘若未获取到目标玩家或目标玩家死亡，则返回
            Player targetPlayer = level().getPlayerByUUID(this.targetPlayerUUID);
            if (targetPlayer == null || !targetPlayer.isAlive()) {
                this.discard();
                return;
            }

            this.center = targetPlayer.position().add(new Vec3(0, 0.5, 0));

            // 通过速度更新角度
            this.angle += this.speed;
            if (this.angle > Math.PI * 2) {
                this.angle -= Math.PI * 2;
            }

            // 获取方向向量
            Vec3 direction = rotateAroundAxis(this.startOffset, this.axis, this.angle); // 注意起始方向向量是固定的，这个方法并不会改变起始方向向量，在这里是通过不断改变angle来进行旋转的

            // 设置位置
            this.setPos(new Vec3(this.center.x + direction.x * this.radius, this.center.y + direction.y * this.radius, this.center.z + direction.z * this.radius));
            this.lookAt(EntityAnchorArgument.Anchor.EYES, center);
        }
    }

    // 设置要跟随的玩家
    public void setTargetPlayer(Player player) {
        this.targetPlayerUUID = player.getUUID();
        this.center = player.position();
    }

    // 设置要展示的物品(通过getSlot(0).set来设置展示物品)
    public void setDisplayItem(ItemStack itemStack) {
        this.getSlot(0).set(itemStack);
    }

    // 获取当前展示的物品
    public ItemStack getDisplayItem() {
        return this.getSlot(0).get();
    }

    // 获取起始方向
    public Vec3 getStartOffset() {
        return this.startOffset;
    }

    // 随机生成旋转轴和起始方向
    public void setRandomOrbit(double radius, double speed, RandomSource random) {
        this.radius = radius;
        this.speed = speed;
        this.angle = random.nextDouble() * Math.PI * 2;

        // 1.生成随机单位向量作为旋转轴
        this.axis = generateRandomAxisUnitVector(random);

        // 2.生成垂直于旋转轴的起始方向向量 注意单位化！
        this.startOffset = generateRandomPerpendicularUnitVector(this.axis, random).normalize();
    }

    // 生成随机旋转轴单位向量
    private Vec3 generateRandomAxisUnitVector(RandomSource random) {
        double x, y, z, len;
        do {
            x = random.nextDouble() * 2 - 1;
            y = random.nextDouble() * 2 - 1;
            z = random.nextDouble() * 2 - 1;
            len = Math.sqrt(x * x + y * y + z * z);
        } while (len < 0.01 || len > 1);
        return new Vec3(x/len, y/len, z/len);
    }

    // 生成垂直于给定向量的随机单位向量
    private Vec3 generateRandomPerpendicularUnitVector(Vec3 axis, RandomSource random) {
        Vec3 perpendicular;
        if (Math.abs(axis.y) < 0.999) {
            perpendicular = axis.cross(new Vec3(0, 1, 0)); // 求两向量向量积
        } else {
            perpendicular = axis.cross(new Vec3(1, 0 ,0));
        }

        double randomAngle = random.nextDouble() * Math.PI * 2;
        return rotateAroundAxis(perpendicular, axis, randomAngle);
    }

    // 罗德里格斯旋转公式(让方向向量绕旋转轴旋转) (方向向量,旋转轴向量,旋转角度)
    private Vec3 rotateAroundAxis(Vec3 v, Vec3 axis, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double dot = axis.dot(v); // 求两向量数量积

        Vec3 parallel = axis.scale(dot);
        Vec3 perpendicular = v.subtract(parallel); // 这里由于原来v就垂直于轴所以perpendicular就等于v，倘若v不垂直于轴，则这里能获得一个垂直于轴的向量
        Vec3 cross = axis.cross(v); // 生成一个同时垂直于方向向量和轴的向量，方向向量加上这个向量就是新的方向向量

        Vec3 rotatedPerp = perpendicular.scale(cos).add(cross.scale(sin)); // 用叉乘向量和垂直向量作为两个正交基表示新向量
        return parallel.add(rotatedPerp);
    }
}
