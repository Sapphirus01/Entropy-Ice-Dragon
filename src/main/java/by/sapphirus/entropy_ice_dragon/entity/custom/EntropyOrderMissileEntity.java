package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.entity.EIDEntities;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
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

import java.util.*;

public class EntropyOrderMissileEntity extends AbstractArrow {
    // 设置旋转、飞行速度和触地补偿
    private float rotation;
    private float speed = 1f;
    public Vec2 groundedOffset = new Vec2(0, 0);

    // 发射位置和最大飞行距离
    private Vec3 launchPosition;
    private static final double MAX_DISTANCE = 80;

    // MC实体系统的注册构造方法
    public EntropyOrderMissileEntity(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
    }

    // 可指定发射者的构造方法
    public EntropyOrderMissileEntity(LivingEntity shooter, Level level) {
        super(
                EIDEntities.ENTROPY_ICICLE.get(),
                shooter,
                level,
                new ItemStack(EIDItems.ENTROPY_ICICLE.get()),
                null); // 这里的物品是拾起弹射物时获得的物品
    }

    // 可指定生成位置的构造方法
    public EntropyOrderMissileEntity(Level level, double x, double y, double z) {
        super(EIDEntities.ENTROPY_ICICLE.get(), level);
        this.setPos(x, y, z);
    }

    // 可指定生成位置和发射者的构造方法
    public EntropyOrderMissileEntity(LivingEntity shooter, Level level, double x, double y, double z) {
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
        Player player = (Player) this.getOwner();
        if (player != null) {
            Vec3 targetPos = getTargetedEntityOrBlockPos(player, 80);
            double distance = targetPos.distanceTo(player.position());
            double time = distance / this.speed;

            for (int i = 1; i <= player.getData(EIDAttachments.ENTROPY_ORDER_MISSILE_AMPLIFIER) + 1; i++){
                double angle = Math.PI * 2 / (player.getData(EIDAttachments.ENTROPY_ORDER_MISSILE_AMPLIFIER) + 1);
                OrbitingEntropyOrderMissileItemDisplayEntity display = OrbitingEntropyOrderMissileItemDisplayManager.getInstance().createOrbitingItem(player, Objects.requireNonNull(player.getServer()).getLevel(player.level().dimension()), EIDItems.ENTROPY_ICE_DRAGON.get().getDefaultInstance(), this.uuid, 0.3, angle * i, time);
            }
        }

        Vec3 direction = this.getOwner().getLookAngle();
        this.shoot(direction.x, direction.y, direction.z, this.speed, 0);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && !this.isGrounded()) {
            this.level().broadcastEntityEvent(this, (byte) 5); // 广播飞行事件给客户端
        }

        if (this.launchPosition != null) {
            double distance = this.position().distanceTo(this.launchPosition);
            if (distance > MAX_DISTANCE && !this.level().isClientSide) {
                OrbitingEntropyOrderMissileItemDisplayManager.getInstance().destroyAllForPlayer(((Player) this.getOwner()).getUUID());
                this.level().broadcastEntityEvent(this, (byte) 6); // 广播消失事件给服务端
                this.discard();
            }
        }
        super.tick();
    }

    // 击中实体后执行的逻辑
    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);
        Entity entity = result.getEntity();
        if (entity instanceof LivingEntity livingEntity) {
            Player shooter = (Player) this.getOwner();
            int amplifier = shooter.getData(EIDAttachments.ENTROPY_ORDER_MISSILE_AMPLIFIER);
            livingEntity.addEffect(new MobEffectInstance(EIDEffects.TIME_STOP_EFFECT, 80 * (amplifier + 1), amplifier));
            Collection<MobEffectInstance> effectInstances = livingEntity.getActiveEffects();
            List<MobEffectInstance> newEffectInstances = new ArrayList<>();
            for (MobEffectInstance effectInstance : effectInstances) {
                if (effectInstance.getEffect() == EIDEffects.TIME_STOP_EFFECT) {
                    continue;
                }
                MobEffectInstance newEffectInstance = new MobEffectInstance(effectInstance.getEffect());
                newEffectInstances.add(newEffectInstance);
                livingEntity.removeEffect(effectInstance.getEffect());
            }
            for (MobEffectInstance effectInstance : newEffectInstances) {
                MobEffectInstance newEffectInstance = new MobEffectInstance(effectInstance.getEffect(), (int) (effectInstance.getDuration() * (1 - (amplifier + 1) * 0.2)), effectInstance.getAmplifier() - 1);
                livingEntity.addEffect(newEffectInstance);
            }
        }
        entity.hurt(this.damageSources().thrown(this, this.getOwner()), 10 * (this.getOwner().getData(EIDAttachments.ENTROPY_ORDER_MISSILE_AMPLIFIER) + 1));
        if (!this.level().isClientSide) {
            OrbitingEntropyOrderMissileItemDisplayManager.getInstance().destroyAllForPlayer(((Player) this.getOwner()).getUUID());
            this.level().broadcastEntityEvent(this, (byte) 6); // 广播消失事件给服务端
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
            OrbitingEntropyOrderMissileItemDisplayManager.getInstance().destroyAllForPlayer(((Player) this.getOwner()).getUUID());
            this.level().broadcastEntityEvent(this, (byte) 6); // 广播消失事件给服务端
            this.discard();
        }
    }

    // 在客户端播放各种粒子效果
    @Override
    public void handleEntityEvent(byte id) {
        if (id == 5) {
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

    // 重力设置
    @Override
    protected double getDefaultGravity() {
        return 0.0; // 无重力
    }

    // 玩家碰到弹射物实体后，获得对应物品
    protected @NotNull ItemStack getDefaultPickupItem() {
        return new ItemStack(EIDItems.ENTROPY_ICICLE.get());
    }

    // 获取是否碰到方块
    public boolean isGrounded() {
        return this.inGround;
    }

    // 获取渲染旋转
    public float getRenderingRotation() {
        this.rotation += 0.5f;
        if (this.rotation >= 360) {
            this.rotation = 0;
        }
        return this.rotation;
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
