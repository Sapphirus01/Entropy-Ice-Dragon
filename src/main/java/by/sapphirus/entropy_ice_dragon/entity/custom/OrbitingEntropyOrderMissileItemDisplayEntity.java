package by.sapphirus.entropy_ice_dragon.entity.custom;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class OrbitingEntropyOrderMissileItemDisplayEntity extends Display.ItemDisplay {
    // 1. Entity Data字段
    private static final EntityDataAccessor<Optional<UUID>> DATA_TARGET_PLAYER_UUID =
            SynchedEntityData.defineId(
                    OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Optional<UUID>> DATA_TARGET_PROJECTILE_UUID =
            SynchedEntityData.defineId(
                    OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Float> DATA_SPEED =
            SynchedEntityData.defineId(
                    OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_TIME =
            SynchedEntityData.defineId(
                    OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AXIS =
            SynchedEntityData.defineId(
                    OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_START_OFFSET =
            SynchedEntityData.defineId(
                    OrbitingEntropyOrderMissileItemDisplayEntity.class, EntityDataSerializers.VECTOR3);

    // 固定参数
    private UUID targetPlayerUUID;
    private UUID targetProjectileUUID;
    private Vec3 axis;
    private Vec3 startOffset;
    private double speed;
    private double time;

    // 客户端独立计算用的变量
    private int clientAddParticleTimer = 0;
    private static final int ADD_PARTICLE_INTERVAL = 2;
    private float clientAngle = 0;
    private double radius = 2;
    private final double RADIUS = 2;

    // 服务端距离检查相关
    private int serverDistanceCheckTimer = 0;
    private static final int DISTANCE_CHECK_INTERVAL = 20; // 每20tick检查一次距离
    private static final double MAX_DISTANCE = 120; // 最大允许距离，超过则重置

    public OrbitingEntropyOrderMissileItemDisplayEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TARGET_PLAYER_UUID, Optional.empty());
        builder.define(DATA_TARGET_PROJECTILE_UUID, Optional.empty());
        builder.define(DATA_SPEED, 0.1f);
        builder.define(DATA_TIME, 20f);
        builder.define(DATA_AXIS, new Vector3f(0, 1, 0));
        builder.define(DATA_START_OFFSET, new Vector3f(1, 0, 0));
    }

    @Override
    public void tick() {
        super.tick();
        this.setNoGravity(true);

        if (level().isClientSide) {
            tickClient();
        } else {
            tickServer();
        }
    }

    // 客户端tick逻辑 - 完全自主计算位置
    private void tickClient() {
        Optional<UUID> targetPlayerUUID = this.entityData.get(DATA_TARGET_PLAYER_UUID);
        if (targetPlayerUUID.isEmpty()) {
            return;
        }

        Player targetPlayer = level().getPlayerByUUID(targetPlayerUUID.get());
        if (targetPlayer == null || !targetPlayer.isAlive()) {
            return;
        }

        AABB area = targetPlayer.getBoundingBox().inflate(80);
        Optional<UUID> targetProjectileUUID = this.entityData.get(DATA_TARGET_PROJECTILE_UUID);
        List<Entity> entityList = targetPlayer.level().getEntities(targetPlayer, area, entity -> entity.getUUID().equals(targetProjectileUUID.get())); // 只保留活的实体

        if (entityList.isEmpty()) {
            return;
        }

        float time = this.entityData.get(DATA_TIME);
        this.radius -= this.RADIUS / time;
        float speed = this.entityData.get(DATA_SPEED);

        Vector3f axisVector3f = this.entityData.get(DATA_AXIS);
        Vector3f startOffsetVector3f = this.entityData.get(DATA_START_OFFSET);
        Vec3 axis = new Vec3(axisVector3f.x, axisVector3f.y, axisVector3f.z);
        Vec3 startOffset = new Vec3(startOffsetVector3f.x, startOffsetVector3f.y, startOffsetVector3f.z);

        // 更新角度
        this.clientAngle += speed;
        if (this.clientAngle > Math.PI * 2) {
            this.clientAngle -= (float) (Math.PI * 2);
        }

        // 计算位置
        Vec3 center = entityList.getFirst().position();
        Vec3 direction = rotateAroundAxis(startOffset, axis, this.clientAngle);
        Vec3 newPos = new Vec3(
                center.x + direction.x * this.radius,
                center.y + direction.y * this.radius,
                center.z + direction.z * this.radius);

        // 添加粒子效果(2tick添加一次，防止粒子效果过多)
        this.clientAddParticleTimer++;
        if (this.clientAddParticleTimer >= ADD_PARTICLE_INTERVAL) {
            this.clientAddParticleTimer = 0;
            this.level().addParticle(ParticleTypes.DRAGON_BREATH, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        }

        // 客户端设置位置
        this.setPos(newPos.x, newPos.y, newPos.z);
        this.lookAt(EntityAnchorArgument.Anchor.EYES, center);
    }

    // 服务端tick逻辑 - 只检查距离，不计算位置
    private void tickServer() {
        if (this.targetPlayerUUID == null) {
            return;
        }

        Player targetPlayer = level().getPlayerByUUID(this.targetPlayerUUID);
        if (targetPlayer == null || !targetPlayer.isAlive()) {
            this.discard();
            return;
        }

        // 定期检查距离
        this.serverDistanceCheckTimer++;
        if (this.serverDistanceCheckTimer >= DISTANCE_CHECK_INTERVAL) {
            this.serverDistanceCheckTimer = 0;
            checkAndResetPosition(targetPlayer);
        }
    }

    // 检查距离，如果太远则重置位置到玩家下方50格
    private void checkAndResetPosition(Player targetPlayer) {
        double distance = this.distanceTo(targetPlayer);

        if (distance > MAX_DISTANCE) {
            // 实体离玩家太远，重置到玩家下方50格
            Vec3 resetPos = targetPlayer.position().add(0, -40, 0);
            this.setPosRaw(resetPos.x, resetPos.y, resetPos.z);

        }
    }

    public void setTargetPlayer(Player player) {
        this.targetPlayerUUID = player.getUUID();
        if (!level().isClientSide) {
            this.entityData.set(DATA_TARGET_PLAYER_UUID, Optional.of(player.getUUID()));
        }
    }

    public void setTargetProjectile(UUID uuid) {
        this.targetProjectileUUID = uuid;
        if (!level().isClientSide) {
            this.entityData.set(DATA_TARGET_PROJECTILE_UUID, Optional.of(uuid));
        }
    }

    public void setDisplayItem(ItemStack itemStack) {
        this.getSlot(0).set(itemStack);
    }

    public void setOrbit(Vec3 axis, double speed, double startAngle, double time) {
        this.axis = axis;
        if (Math.abs(axis.y) < 0.999) {
            this.startOffset = rotateAroundAxis(axis.cross(new Vec3(0, 1, 0)), axis, startAngle);
        } else {
            this.startOffset = rotateAroundAxis(axis.cross(new Vec3(1, 0, 0)), axis, startAngle);
        }
        this.speed = speed;
        this.time = time;
        if (!level().isClientSide) {
            syncParametersToClient();
        }
    }

    private void syncParametersToClient() {
        this.entityData.set(DATA_SPEED, (float) this.speed);
        this.entityData.set(DATA_TIME, (float) this.time);
        this.entityData.set(
                DATA_AXIS, new Vector3f((float) this.axis.x, (float) this.axis.y, (float) this.axis.z));
        this.entityData.set(
                DATA_START_OFFSET,
                new Vector3f(
                        (float) this.startOffset.x, (float) this.startOffset.y, (float) this.startOffset.z));
    }

    private Vec3 rotateAroundAxis(Vec3 v, Vec3 axis, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        Vec3 cross = axis.cross(v);

        return v.scale(cos).add(cross.scale(sin));
    }
}
