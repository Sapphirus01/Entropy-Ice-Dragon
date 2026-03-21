package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class EntropyIceProjectileEntity extends AbstractArrow {
    // 设置旋转和触地补偿
    private float rotation;
    public Vec2 groundedOffset = new Vec2(0,0);

    // 设置弹射物被召唤时的生长参数
    private int growthTicks = 0;
    private static final int MAX_GROWTH_TICK = 30;
    private boolean isGrowing = true;

    // 发射位置和最大飞行距离
    private Vec3 launchPosition;
    private static final double MAX_DISTANCE = 128;


    // MC实体系统的注册构造方法
    public EntropyIceProjectileEntity(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
    }

    // 可指定发射者的构造方法
    public EntropyIceProjectileEntity(LivingEntity shooter, Level level) {
        super(EIDEntities.ENTROPY_ICE_PROJECTILE.get(), shooter, level, new ItemStack(EIDItems.ENTROPY_ICE_PROJECTILE.get()), null); // 这里的物品是拾起弹射物时获得的物品
    }

    // 可指定生成位置的构造方法
    public EntropyIceProjectileEntity(Level level, double x, double y, double z) {
        super(EIDEntities.ENTROPY_ICE_PROJECTILE.get(), level);
        this.setPos(x, y, z);
    }

    // 可指定生成位置和发射者的构造方法
    public EntropyIceProjectileEntity(LivingEntity shooter, Level level, double x, double y, double z) {
        super(EIDEntities.ENTROPY_ICE_PROJECTILE.get(), shooter, level,
                new ItemStack(EIDItems.ENTROPY_ICE_PROJECTILE.get()), null);// 这里的物品是拾起弹射物时获得的物品
        this.setPos(x, y, z);
    }

    // 记录添加到世界时的位置作为发射点
    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        this.launchPosition = this.position();
    }

    // tick()方法
    @Override
    public void tick() {
        // 处理生长阶段
        if (isGrowing) {
            growthTicks++;

            // 在客户端生成粒子效果
            if (this.level().isClientSide) {
                spawnGrowthParticles();
            }

            // 生长完成后，准备发射
            if (growthTicks >= MAX_GROWTH_TICK) {
                isGrowing = false;
                growthTicks = MAX_GROWTH_TICK;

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
                spawnTrailParticles();
            }

            if (launchPosition != null) {
                double distance = this.position().distanceTo(launchPosition);
                if (distance > MAX_DISTANCE) {
                    if (!this.level().isClientSide) {
                        this.level().broadcastEntityEvent(this,(byte)3); // 广播消失事件给服务端
                        this.discard();
                    }
                }
            }

            super.tick();
        }
    }

    // 玩家碰到弹射物实体后，获得对应物品
    @Override
    protected @NotNull ItemStack getDefaultPickupItem() {
        return new ItemStack(EIDItems.ENTROPY_ICE_PROJECTILE.get());
    }

    // 获取渲染旋转
    public float getRenderingRotation() {
        rotation += 0.5f;
        if (rotation >= 360) {
            rotation = 0;
        }
        return rotation;
    }

    // 获取是否碰到方块
    public boolean isGrounded() {
        return inGround;
    }

    // 击中实体后执行的逻辑
    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);
        Entity entity = result.getEntity();
        // 重置无敌帧
        if (entity instanceof LivingEntity livingEntity) {
            livingEntity.invulnerableTime = 0;
        }
        entity.hurt(this.damageSources().thrown(this, this.getOwner()), 10);

        if (!this.level().isClientSide) {
            this.level().broadcastEntityEvent(this,(byte)3); // 广播消失事件给服务端
            this.discard();
        }
    }

    // 击中方块后执行的逻辑
    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);
        // 记录击中地面时的旋转角度
        if (this.groundedOffset == null) {
            this.groundedOffset = new Vec2(this.getXRot(), this.getYRot());
        }

        if (!this.level().isClientSide) {
            this.level().broadcastEntityEvent(this,(byte)3); // 广播消失事件给服务端
            this.discard();
        }

    }

    // 在客户端播放命中粒子效果
    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            // 击中效果
            for (int i = 0; i < 16; i++) {
                this.level().addParticle(
                        ParticleTypes.SNOWFLAKE,
                        this.getX(),this.getY(),this.getZ(),
                        (random.nextDouble() - 0.5) * 0.5,
                        (random.nextDouble() - 0.5) * 0.5,
                        (random.nextDouble() - 0.5) * 0.5
                );
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    // 重力设置
    @Override
    protected double getDefaultGravity() {
        return 0.0; // 无重力
    }

    // 设置发射方向和速度
    public void shootTowardsLookTarget(LivingEntity shooter) {
        Vec3 lookAngle = shooter.getLookAngle();
        // 设置弹射物的速度向量(x轴方向分量，y轴方向分量，z轴方向分量，速度，散布)
        this.shoot(lookAngle.x, lookAngle.y, lookAngle.z, 1.5f, 0);
        this.setOwner(shooter);
    }

    // 获取当前缩放比例
    public float getScale() {
        if (isGrowing) {
            return 0.1f + (0.9f * ((float)growthTicks / MAX_GROWTH_TICK));
        }
        return 1.0f;
    }

    // 获取是否正在生长
    public boolean isGrowing() {
        return isGrowing;
    }

    // 获取生长进度
    public float getGrowthProgress() {
        return (float)growthTicks / MAX_GROWTH_TICK;
    }

    // 生成生长粒子
    private void spawnGrowthParticles() {
        for (int i = 0; i < 2; i++) {
            double offsetX = (random.nextDouble() - 0.5) * 0.3;
            double offsetY = (random.nextDouble() - 0.5) * 0.3;
            double offsetZ = (random.nextDouble() - 0.5) * 0.3;

            this.level().addParticle(
                    ParticleTypes.SNOWFLAKE,
                    this.getX() + offsetX,
                    this.getY() + offsetY,
                    this.getZ() + offsetZ,
                    0, 0, 0
            );
        }
    }

    // 生成飞行拖尾粒子
    private void spawnTrailParticles() {
        this.level().addParticle(
                ParticleTypes.END_ROD,
                this.getX(), this.getY(), this.getZ(),
                0, 0, 0
        );
    }
}
