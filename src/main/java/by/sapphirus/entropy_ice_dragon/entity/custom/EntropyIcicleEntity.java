package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.sound.EIDSounds;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.jetbrains.annotations.NotNull;

public class EntropyIcicleEntity extends AbstractArrow {
    // 设置旋转和触地补偿
    private float rotation;
    public Vec2 groundedOffset = new Vec2(0, 0);

    // 设置弹射物被召唤时的生长参数
    private int growthTicks = 0;
    private static final int MAX_GROWTH_TICK = 30;
    private boolean isGrowing = true;

    // 发射位置和最大飞行距离
    private Vec3 launchPosition;
    private static final double MAX_DISTANCE = 100;

    // MC实体系统的注册构造方法
    public EntropyIcicleEntity(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
    }

    // 可指定发射者的构造方法
    public EntropyIcicleEntity(LivingEntity shooter, Level level) {
        super(
                EIDEntities.ENTROPY_ICICLE.get(),
                shooter,
                level,
                new ItemStack(EIDItems.ENTROPY_ICICLE.get()),
                null); // 这里的物品是拾起弹射物时获得的物品
    }

    // 可指定生成位置的构造方法
    public EntropyIcicleEntity(Level level, double x, double y, double z) {
        super(EIDEntities.ENTROPY_ICICLE.get(), level);
        this.setPos(x, y, z);
    }

    // 可指定生成位置和发射者的构造方法
    public EntropyIcicleEntity(LivingEntity shooter, Level level, double x, double y, double z) {
        super(
                EIDEntities.ENTROPY_ICICLE.get(),
                shooter,
                level,
                new ItemStack(EIDItems.ENTROPY_ICICLE.get()),
                null); // 这里的物品是拾起弹射物时获得的物品
        this.setPos(x, y, z);
    }

    // 记录添加到世界时的位置作为发射点
    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        this.launchPosition = this.position();
        this.playSound(EIDSounds.ENTROPY_ICICLE_GENERATION.get(), 3f, 1f);
        this.setSoundEvent(EIDSounds.ENTROPY_ICICLE_HIT.get());
    }

    // tick()方法
    @Override
    public void tick() {
        // 处理生长阶段
        if (this.isGrowing) {
            this.growthTicks++;

            // 在客户端生成粒子效果
            if (this.level().isClientSide) {
                this.level().broadcastEntityEvent(this, (byte) 4); // 广播生长事件给服务端
            }

            // 生长完成后，准备发射
            if (this.growthTicks >= MAX_GROWTH_TICK) {
                this.isGrowing = false;
                this.growthTicks = MAX_GROWTH_TICK;

                if (this.getOwner() instanceof LivingEntity shooter) {
                    this.shootTowardsLookTarget(shooter);
                }
            }

            // 生长期间不调用父类的tick（不移动）
            this.baseTick();
        } else {
            // 生长完成后正常飞行
            // 添加飞行拖尾粒子
            if (this.level().isClientSide && !this.isGrounded()) {
                this.level().broadcastEntityEvent(this, (byte) 5); // 广播飞行事件给服务端
            }

            if (this.launchPosition != null) {
                double distance = this.position().distanceTo(this.launchPosition);
                if (distance > MAX_DISTANCE && !this.level().isClientSide) {
                    this.level().broadcastEntityEvent(this, (byte) 6); // 广播消失事件给服务端
                    this.discard();
                }
            }
            super.tick();
        }
    }

    // 玩家碰到弹射物实体后，获得对应物品
    @Override
    protected @NotNull ItemStack getDefaultPickupItem() {
        return new ItemStack(EIDItems.ENTROPY_ICICLE.get());
    }

    // 击中实体后执行的逻辑
    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        this.playSound(EIDSounds.ENTROPY_ICICLE_HIT.get(), 3f, 1f);
        super.onHitEntity(result);
        Entity entity = result.getEntity();
        // 重置无敌帧
        if (entity instanceof LivingEntity livingEntity) {
            livingEntity.invulnerableTime = 0;
        }
        entity.hurt(this.damageSources().thrown(this, this.getOwner()), 10);

        if (!this.level().isClientSide) {
            this.level().broadcastEntityEvent(this, (byte) 6); // 广播消失事件给服务端
            this.discard();
        }
    }

    // 击中方块后执行的逻辑
    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        this.playSound(EIDSounds.ENTROPY_ICICLE_HIT.get(), 3f, 1f);
        super.onHitBlock(result);
        // 记录击中地面时的旋转角度
        if (this.groundedOffset == null) {
            this.groundedOffset = new Vec2(this.getXRot(), this.getYRot());
        }

        if (!this.level().isClientSide) {
            this.level().broadcastEntityEvent(this, (byte) 6); // 广播消失事件给服务端
            this.discard();
        }
    }

    // 重力设置
    @Override
    protected double getDefaultGravity() {
        return 0.0; // 无重力
    }

    // 在客户端播放各种粒子效果
    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) {
            for (int i = 0; i < 1; i++) {
                double offsetX = (random.nextDouble() - 0.5) * 0.4;
                double offsetY = (random.nextDouble() - 0.5) * 0.4;
                double offsetZ = (random.nextDouble() - 0.5) * 0.4;

                this.level()
                        .addParticle(
                                ParticleTypes.SNOWFLAKE,
                                this.getX() + offsetX,
                                this.getY() + offsetY,
                                this.getZ() + offsetZ,
                                0,
                                0,
                                0);
            }
        } else if (id == 5) {
            this.level().addParticle(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 0, 0, 0);

        } else if (id == 6) {
            // 击中效果
            for (int i = 0; i < 20; i++) {
                this.level()
                        .addParticle(
                                ParticleTypes.SNOWFLAKE,
                                this.getX(),
                                this.getY(),
                                this.getZ(),
                                (random.nextDouble() - 0.5) * 0.5,
                                (random.nextDouble() - 0.5) * 0.5,
                                (random.nextDouble() - 0.5) * 0.5);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }


    // 获取渲染旋转
    public float getRenderingRotation() {
        this.rotation += 0.5f;
        if (this.rotation >= 360) {
            this.rotation = 0;
        }
        return this.rotation;
    }

    // 获取是否碰到方块
    public boolean isGrounded() {
        return this.inGround;
    }

    // 设置发射方向和速度
    public void shootTowardsLookTarget(LivingEntity shooter) {
        if (shooter instanceof Player player) {
            Vec3 targetPos = getTargetedEntityOrBlockPos(player, 128);
            Vec3 direction =
                    targetPos.subtract(this.position()).normalize(); // subtract 坐标相减，normalize 单位化
            this.shoot(
                    direction.x, direction.y, direction.z, 2f, 0); // 设置弹射物的速度向量(x轴方向分量，y轴方向分量，z轴方向分量，速度，散布)
        } else {
            Vec3 lookAngle = shooter.getLookAngle();
            this.shoot(lookAngle.x, lookAngle.y, lookAngle.z, 2f, 0);
            this.setOwner(shooter);
        }
    }

    // 获取当前缩放比例
    public float getScale() {
        if (this.isGrowing) {
            return 0.1f + (0.9f * ((float) growthTicks / MAX_GROWTH_TICK));
        }
        return 1.0f;
    }

    // 获取是否正在生长
    public boolean isGrowing() {
        return this.isGrowing;
    }

    // 获取生长进度
    public float getGrowthProgress() {
        return (float) this.growthTicks / MAX_GROWTH_TICK;
    }

    // 射线检测，以获得玩家准星所对实体或方块位置
    private Vec3 getTargetedEntityOrBlockPos(Player player, double maxDistance) {
        // 获得射线检测终点位置
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookAngle = player.getLookAngle(); // 这是个单位向量
        Vec3 endPos =
                eyePos.add(lookAngle.x * maxDistance, lookAngle.y * maxDistance, lookAngle.z * maxDistance);

        // 先检测实体
        // 实体检测没有直接的接口，所以我们以沿着视线方向的扩展区域为搜索区域，获取所有实体
        // 创建搜索区域
        AABB searchBox =
                player
                        .getBoundingBox()
                        .expandTowards(lookAngle.scale(maxDistance)) // 柱体区域的高沿视角方向，长度为最大距离
                        .inflate(1); // 半径为1

        // 使用 Level 中的 getEntities 方法获取区域内所有实体
        List<Entity> candidates =
                player
                        .level()
                        .getEntities(
                                player,
                                searchBox,
                                entity -> {
                                    return entity instanceof LivingEntity;
                                });

        // 找出最近的被射线击中的实体位置
        double closestDistance = Double.MAX_VALUE;
        Optional<Vec3> targetPoint = Optional.empty();

        for (Entity entity : candidates) {
            // 使用 AABB 自带的 clip 方法计算射线交点
            Optional<Vec3> hitPoint =
                    entity.getBoundingBox().clip(eyePos, endPos); // 指定射线起点和终点，对单一实体进行的射线检测
            if (hitPoint.isPresent()) {
                double distance = hitPoint.get().distanceTo(eyePos);
                if (distance < closestDistance) {
                    closestDistance = distance;
                    targetPoint = hitPoint;
                }
            }
        }
        if (targetPoint.isPresent()) {
            return targetPoint.get();
        }

        // 没有实体，再检测方块
        ClipContext context =
                new ClipContext(eyePos, endPos, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player);

        BlockHitResult blockHitResult = player.level().clip(context); // 指定起点和终点，检测并返回离起点最近的方块

        if (blockHitResult.getType() == HitResult.Type.BLOCK) {
            return blockHitResult.getLocation();
        }

        return endPos;
    }
}
