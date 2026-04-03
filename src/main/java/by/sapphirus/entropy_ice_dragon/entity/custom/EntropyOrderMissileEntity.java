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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

public class EntropyOrderMissileEntity extends AbstractArrow {
    // 设置旋转和触地补偿
    private float rotation;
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
        OrbitingEntropyOrderMissileItemDisplayEntity display = OrbitingEntropyOrderMissileItemDisplayManager.getInstance().createOrbitingItem(player, Objects.requireNonNull(player.getServer()).getLevel(player.level().dimension()), EIDItems.ENTROPY_ICE_DRAGON.get().getDefaultInstance(), this.uuid, 1.5, 0.2);

        Vec3 direction = this.getOwner().getLookAngle();
        this.shoot(direction.x, direction.y, direction.z, 0.5f, 0);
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

    // 玩家碰到弹射物实体后，获得对应物品
    protected @NotNull ItemStack getDefaultPickupItem() {
        return new ItemStack(EIDItems.ENTROPY_ICICLE.get());
    }

    // 击中实体后执行的逻辑
    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);
        Entity entity = result.getEntity();
        if (entity instanceof LivingEntity livingEntity) {
            Player shooter = (Player) this.getOwner();
            livingEntity.addEffect(new MobEffectInstance(EIDEffects.TIME_STOP_EFFECT, 80 * (shooter.getData(EIDAttachments.ENTROPY_ORDER_MISSILE_AMPLIFIER) + 1), shooter.getData(EIDAttachments.ENTROPY_ORDER_MISSILE_AMPLIFIER)));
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
}
