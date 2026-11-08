package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class OrbitingEntropyIcicleItemDisplayEntity extends Display.ItemDisplay {
  // Shared with projectile handoffs so leaving the smaller orbit never causes a size jump.
  public static final float MODEL_SCALE = 1.08F;
  private static final DustParticleOptions NORMAL_DUST =
      new DustParticleOptions(new Vector3f(0.38F, 0.78F, 1.0F), 0.7F);
  private static final DustParticleOptions CHAOS_DUST =
      new DustParticleOptions(new Vector3f(0.24F, 0.05F, 0.34F), 0.7F);

  // Both sides evaluate synchronized orbit parameters against the same world-time epoch.
  // Server positions keep entity tracking accurate; clients do not accumulate a separate phase.
  // 存储目标玩家的UUID
  private static final EntityDataAccessor<Optional<UUID>> DATA_TARGET_PLAYER_UUID =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.OPTIONAL_UUID);
  // 存储轨道半径
  private static final EntityDataAccessor<Float> DATA_RADIUS =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.FLOAT);
  // 存储旋转速度
  private static final EntityDataAccessor<Float> DATA_SPEED =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.FLOAT);
  // 存储旋转轴向量(mc只提供了vector3f的序列化器)
  private static final EntityDataAccessor<Vector3f> DATA_AXIS =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.VECTOR3);
  // 存储起始方向向量
  private static final EntityDataAccessor<Vector3f> DATA_START_OFFSET =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.VECTOR3);
  private static final EntityDataAccessor<Long> DATA_ORBIT_EPOCH =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.LONG);
  private static final EntityDataAccessor<Long> DATA_REFILL_EPOCH =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.LONG);
  private static final EntityDataAccessor<Long> DATA_FINALE_END =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.LONG);
  private static final EntityDataAccessor<Integer> DATA_FINALE_INDEX =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> DATA_FINALE_COUNT =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Float> DATA_FINALE_START_SCALE =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Long> DATA_FINALE_GROWTH_EPOCH =
      SynchedEntityData.defineId(
          OrbitingEntropyIcicleItemDisplayEntity.class, EntityDataSerializers.LONG);

  // 固定参数 - 每次生成物品展示实体后这些变量都会固定 - 成员变量 -> 局部变量
  private UUID targetPlayerUUID; // 跟随的玩家UUID
  private Vec3 axis; // 旋转轴
  private Vec3 startOffset; // 起始方向
  private double radius;
  private double speed;

  public OrbitingEntropyIcicleItemDisplayEntity(EntityType<?> entityType, Level level) {
    super(entityType, level);
  }

  // 3.添加方法，在实体创建时初始化同步数据，设置默认值
  @Override
  protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
    super.defineSynchedData(builder);
    builder.define(DATA_TARGET_PLAYER_UUID, Optional.empty()); // 默认没有目标玩家
    builder.define(DATA_RADIUS, 1.0f); // 默认半径1
    builder.define(DATA_SPEED, 0.1f); // 默认速度0.1
    builder.define(DATA_AXIS, new Vector3f(0, 1, 0)); // 默认绕y轴旋转
    builder.define(DATA_START_OFFSET, new Vector3f(1, 0, 0)); // 默认x轴方向
    builder.define(DATA_ORBIT_EPOCH, 0L);
    builder.define(DATA_REFILL_EPOCH, -100L);
    builder.define(DATA_FINALE_END, -1L);
    builder.define(DATA_FINALE_INDEX, 0);
    builder.define(DATA_FINALE_COUNT, 15);
    builder.define(DATA_FINALE_START_SCALE, 1.0F);
    builder.define(DATA_FINALE_GROWTH_EPOCH, -1L);
  }

  @Override
  public void tick() {
    super.tick();

    // 4.分离客户端和服务端逻辑
    if (level().isClientSide) {
      tickClient(); // 客户端：根据同步的数据自己计算位置
    } else {
      tickServer();
    }
  }

  @Override
  public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
    // Use network tracking while the owner is outside the client's tracking range.
    Player owner = getTargetPlayer();
    if (!this.level().isClientSide || owner == null || !owner.isAlive() || owner.isRemoved()) {
      super.lerpTo(x, y, z, yRot, xRot, steps);
    }
  }

  // 5.新增客户端tick逻辑，每个客户端独立计算物品位置，无网络延迟
  private void tickClient() {
    // 从同步数据中获取目标玩家UUID
    Optional<UUID> targetPlayerUUID = this.entityData.get(DATA_TARGET_PLAYER_UUID);
    // 如果目标玩家尚未同步，保留网络同步位姿。
    if (targetPlayerUUID.isEmpty()) {
      return;
    }
    // 获取目标玩家，倘若未获取到目标玩家或目标玩家死亡，则返回
    Player targetPlayer = level().getPlayerByUUID(targetPlayerUUID.get());
    if (targetPlayer == null || !targetPlayer.isAlive() || targetPlayer.isRemoved()) {
      return;
    }

    Vec3 newPos = orbitPosition(targetPlayer, 0.0F);
    this.setPos(newPos.x, newPos.y, newPos.z);
    if (!isFinale() && refillScale(0.0F) > 0.5F) {
      spawnTrailParticles();
    }
    Vec3 tangent = orbitTangent(0.0F);
    if (tangent.lengthSqr() > 1.0E-12) {
      // ClientLevel already saved the previous pose; lookAt would overwrite those old angles.
      this.setYRot((float) Math.toDegrees(Math.atan2(-tangent.x, tangent.z)));
      this.setXRot((float) -Math.toDegrees(Math.atan2(tangent.y, tangent.horizontalDistance())));
    }
  }

  private void spawnTrailParticles() {
    boolean chaos = getDisplayItem().getItem() == EIDItems.ENTROPY_CHAOS_ICICLE.get();
    this.level()
        .addParticle(
            chaos ? CHAOS_DUST : NORMAL_DUST, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
    if (!chaos && (this.tickCount & 1) == 0) {
      this.level().addParticle(NORMAL_DUST, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
    }
    int secondaryInterval = chaos ? 2 : 4;
    if (this.tickCount % secondaryInterval == 0) {
      this.level()
          .addParticle(
              chaos ? ParticleTypes.PORTAL : ParticleTypes.SNOWFLAKE,
              this.getX(),
              this.getY(),
              this.getZ(),
              0,
              0,
              0);
    }
  }

  private void tickServer() {
    if (this.targetPlayerUUID == null) {
      this.discard();
      return;
    }
    Player targetPlayer = level().getPlayerByUUID(this.targetPlayerUUID);
    if (targetPlayer == null
        || !targetPlayer.isAlive()
        || targetPlayer.isRemoved()
        || !targetPlayer.hasEffect(EIDEffects.ENTROPY_ICE_STORM_EFFECT)) {
      this.discard();
      return;
    }

    // Keep tracking/chunk ownership at the actual orbit; clients still evaluate the same path.
    this.setPos(orbitPosition(targetPlayer, 0.0F));
  }

  public Vec3 orbitPosition(Player player, float partialTick) {
    return player
        .position()
        .add(0.0, player.getEyeHeight() * 0.5, 0.0)
        .add(orbitOffset(player, partialTick));
  }

  private double orbitRadius(Player player) {
    return this.entityData.get(DATA_RADIUS)
        * DragonVisualScale.relativeTo(player, DragonVisualScale.SCALE_AT_GROWTH_70);
  }

  /** Relative orbit velocity in blocks per tick, including the signed angular speed. */
  public Vec3 orbitVelocity(Player owner, float tickOffset) {
    if (isFinale()) {
      return orbitOffset(owner, tickOffset + 0.01F)
          .subtract(orbitOffset(owner, tickOffset - 0.01F))
          .scale(50);
    }
    return orbitTangent(tickOffset)
        .scale(orbitRadius(owner) * Math.abs(this.entityData.get(DATA_SPEED)));
  }

  /** Samples the same previous-to-current interval as the owner's rendered position. */
  @Nullable
  public Vec3 renderOrbitPosition(float partialTick) {
    Player owner = getTargetPlayer();
    if (owner == null || !owner.isAlive() || owner.isRemoved()) {
      return null;
    }
    float frameTick = Math.clamp(partialTick, 0.0F, 1.0F);
    Vec3 center =
        new Vec3(
            Mth.lerp(frameTick, owner.xOld, owner.getX()),
            Mth.lerp(frameTick, owner.yOld, owner.getY()),
            Mth.lerp(frameTick, owner.zOld, owner.getZ()));
    return center
        .add(0.0, owner.getEyeHeight() * 0.5, 0.0)
        .add(orbitOffset(owner, frameTick - 1.0F));
  }

  public Vec3 renderOrbitTangent(float partialTick) {
    return orbitTangent(Math.clamp(partialTick, 0.0F, 1.0F) - 1.0F);
  }

  private Vec3 orbitDirection(float partialTick) {
    Vector3f start = this.entityData.get(DATA_START_OFFSET);
    Vector3f rotationAxis = this.entityData.get(DATA_AXIS);
    double angle =
        (level().getGameTime() - this.entityData.get(DATA_ORBIT_EPOCH) + partialTick)
            * this.entityData.get(DATA_SPEED);
    return rotateAroundAxis(
        new Vec3(start.x, start.y, start.z),
        new Vec3(rotationAxis.x, rotationAxis.y, rotationAxis.z),
        angle);
  }

  public Vec3 orbitTangent(float partialTick) {
    Player owner = getTargetPlayer();
    if (isFinale() && owner != null) {
      Vec3 velocity = orbitVelocity(owner, partialTick);
      if (velocity.lengthSqr() > 1.0E-10) {
        return velocity.normalize();
      }
    }
    Vector3f rotationAxis = this.entityData.get(DATA_AXIS);
    return new Vec3(rotationAxis.x, rotationAxis.y, rotationAxis.z)
        .cross(orbitDirection(partialTick))
        .normalize()
        .scale(this.entityData.get(DATA_SPEED) < 0.0F ? -1.0 : 1.0);
  }

  public void beginRefill() {
    this.entityData.set(DATA_REFILL_EPOCH, level().getGameTime());
    if (isFinale()) {
      // A normal shot borrows a slot, but cannot remove a crystal from the final salvo.
      this.entityData.set(DATA_FINALE_START_SCALE, 0.0F);
      this.entityData.set(DATA_FINALE_GROWTH_EPOCH, level().getGameTime());
    }
  }

  /** The handed-off icicle leaves an empty slot, then a new crystal grows into its orbit. */
  public float refillScale(float partialTick) {
    if (isFinale()) {
      double now = level().getGameTime() + partialTick;
      long start = this.entityData.get(DATA_FINALE_GROWTH_EPOCH);
      long end = this.entityData.get(DATA_FINALE_END);
      double duration = Math.max(1, Math.min(8, end - start));
      double progress = smooth((now - start) / duration);
      return (float) Mth.lerp(progress, this.entityData.get(DATA_FINALE_START_SCALE), 1.0);
    }
    float progress =
        (float)
            Math.clamp(
                (level().getGameTime() - this.entityData.get(DATA_REFILL_EPOCH) + partialTick - 8.0)
                    / 12.0,
                0.0,
                1.0);
    return progress * progress * (3.0F - 2.0F * progress);
  }

  public boolean isFinale() {
    return this.entityData.get(DATA_FINALE_END) >= 0;
  }

  public int finaleIndex() {
    return isFinale() ? this.entityData.get(DATA_FINALE_INDEX) : -1;
  }

  public void beginFinale(int index, int count, long endTick, boolean newlyAdded) {
    if (isFinale()) {
      return;
    }
    float currentScale = newlyAdded ? 0 : refillScale(0);
    this.entityData.set(DATA_FINALE_INDEX, index);
    this.entityData.set(DATA_FINALE_COUNT, Math.clamp(count, 15, 35));
    this.entityData.set(DATA_FINALE_START_SCALE, currentScale);
    this.entityData.set(DATA_FINALE_GROWTH_EPOCH, level().getGameTime());
    this.entityData.set(DATA_FINALE_END, endTick);
  }

  /** Only expiry calls this fallback for a slot created on the very last authoritative tick. */
  public void completeFinaleGrowth() {
    this.entityData.set(DATA_FINALE_START_SCALE, 1.0F);
  }

  private Vec3 orbitOffset(Player owner, float tickOffset) {
    Vec3 original = orbitDirection(tickOffset).scale(orbitRadius(owner));
    if (!isFinale()) {
      return original;
    }
    int index = this.entityData.get(DATA_FINALE_INDEX);
    int count = this.entityData.get(DATA_FINALE_COUNT);
    int ring = index % 3;
    int slot = index / 3;
    int ringCount = (count + 2 - ring) / 3;
    double age = level().getGameTime() + tickOffset - (this.entityData.get(DATA_FINALE_END) - 20);
    double t = Math.clamp(age / 20, 0, 1);
    // Integrate the accelerating angular speed, so both positions and tangents are continuous.
    double angle =
        slot * Math.PI * 2 / ringCount + ring * 0.43 + age * 0.315 + 0.0023625 * age * age;
    Vec3 axis =
        new Vec3(
                ring == 0 ? 0.14 : ring == 1 ? -0.20 : 0.10,
                1,
                ring == 0 ? 0.18 : ring == 1 ? 0.12 : -0.23)
            .normalize();
    Vec3 basis = axis.cross(new Vec3(0, 0, 1)).normalize();
    double radius =
        (6.4 + ring * 0.85)
            * Math.sqrt(DragonVisualScale.SCALE_AT_GROWTH_70)
            * DragonVisualScale.relativeTo(owner, DragonVisualScale.SCALE_AT_GROWTH_70)
            * (1 - 0.16 * smooth((t - 0.45) / 0.55));
    Vec3 target =
        rotateAroundAxis(basis, axis, angle)
            .scale(radius)
            .add(0, (ring - 1) * 0.23 * owner.getScale(), 0);
    double blend = smooth(age / 14);
    if (blend <= 0) {
      return original;
    }
    if (blend >= 1) {
      return target;
    }
    // Blend along the surrounding shell, not through the caster when two slots face opposite ways.
    Vec3 from = original.normalize();
    Vec3 to = target.normalize();
    Vec3 turnAxis = from.cross(to);
    double dot = Math.clamp(from.dot(to), -1, 1);
    if (turnAxis.lengthSqr() < 1.0E-10) {
      if (dot > 0) {
        return from.scale(Mth.lerp(blend, original.length(), target.length()));
      }
      turnAxis = from.cross(Math.abs(from.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0));
    }
    return rotateAroundAxis(from, turnAxis.normalize(), Math.acos(dot) * blend)
        .scale(Mth.lerp(blend, original.length(), target.length()));
  }

  private static double smooth(double t) {
    t = Math.clamp(t, 0, 1);
    return t * t * t * (10 + t * (-15 + 6 * t));
  }

  // 设置要跟随的玩家
  public void setTargetPlayer(Player player) {
    this.targetPlayerUUID = player.getUUID();

    // 7.修改setTargetPlayer方法，设置目标玩家，并同步到客户端
    if (!level().isClientSide) {
      this.entityData.set(DATA_TARGET_PLAYER_UUID, Optional.of(player.getUUID()));
    }
  }

  public Player getTargetPlayer() {
    return this.entityData
        .get(DATA_TARGET_PLAYER_UUID)
        .map(this.level()::getPlayerByUUID)
        .orElse(null);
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

    // 生成随机单位向量作为旋转轴
    this.axis = generateRandomAxisUnitVector(random);

    // 生成垂直于旋转轴的起始方向向量 注意单位化！
    this.startOffset = generateRandomPerpendicularUnitVector(this.axis, random).normalize();

    // 8.修改setRandomOrbit方法，设置轨道参数，并同步到客户端
    if (!level().isClientSide) {
      this.entityData.set(DATA_ORBIT_EPOCH, level().getGameTime());
      syncParametersToClient();
    }
  }

  // 9.新增同步参数方法，将轨道参数写入Entity Data，供客户端读取
  private void syncParametersToClient() {
    this.entityData.set(DATA_RADIUS, (float) this.radius);
    this.entityData.set(DATA_SPEED, (float) this.speed);
    this.entityData.set(
        DATA_AXIS, new Vector3f((float) this.axis.x, (float) this.axis.y, (float) this.axis.z));
    this.entityData.set(
        DATA_START_OFFSET,
        new Vector3f(
            (float) this.startOffset.x, (float) this.startOffset.y, (float) this.startOffset.z));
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
    return new Vec3(x / len, y / len, z / len);
  }

  // 生成垂直于给定向量的随机单位向量
  private Vec3 generateRandomPerpendicularUnitVector(Vec3 axis, RandomSource random) {
    Vec3 perpendicular;
    if (Math.abs(axis.y) < 0.999) {
      perpendicular = axis.cross(new Vec3(0, 1, 0)); // 求两向量向量积
    } else {
      perpendicular = axis.cross(new Vec3(1, 0, 0));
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
    Vec3 perpendicular =
        v.subtract(parallel); // 这里由于原来v就垂直于轴所以perpendicular就等于v，倘若v不垂直于轴，则这里能获得一个垂直于轴的向量
    Vec3 cross = axis.cross(v); // 生成一个同时垂直于方向向量和轴的向量，方向向量加上这个向量就是新的方向向量

    Vec3 rotatedPerp = perpendicular.scale(cos).add(cross.scale(sin)); // 用叉乘向量和垂直向量作为两个正交基表示新向量
    return parallel.add(rotatedPerp);
  }
}
