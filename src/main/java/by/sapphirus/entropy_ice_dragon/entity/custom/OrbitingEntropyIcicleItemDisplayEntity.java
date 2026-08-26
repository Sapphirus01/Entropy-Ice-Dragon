package by.sapphirus.entropy_ice_dragon.entity.custom;

import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

@Slf4j
public class OrbitingEntropyIcicleItemDisplayEntity extends Display.ItemDisplay {
  private static final DustParticleOptions NORMAL_DUST =
      new DustParticleOptions(new Vector3f(0.38F, 0.78F, 1.0F), 0.7F);
  private static final DustParticleOptions CHAOS_DUST =
      new DustParticleOptions(new Vector3f(0.24F, 0.05F, 0.34F), 0.7F);

  // 标序号的是消除延迟的客户端同步设置，它将“在每一tick服务端计算位置，设置位置，服务端把位置同步给客户端”的工作流改为“服务端将轨道参数同步给客户端，在每一tick客户端计算位置，设置位置”，有效消除了网络延迟
  // 1.添加Entity Data字段，这些字段会通过网络同步到所有的客户端，客户端通过唯一ID获取字段对应值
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

  // 固定参数 - 每次生成物品展示实体后这些变量都会固定 - 成员变量 -> 局部变量
  private UUID targetPlayerUUID; // 跟随的玩家UUID
  private Vec3 axis; // 旋转轴
  private Vec3 startOffset; // 起始方向
  private double radius;
  private double speed;

  // 累加状态 - 这些变量每tick都会增加 - 成员变量
  // 2.添加客户端独立计算用的变量
  private float clientAngle = 0; // 当前角度

  // 服务端距离检查相关
  private int serverDistanceCheckTimer = 0;
  private static final int DISTANCE_CHECK_INTERVAL = 20; // 每20tick检查一次距离
  private static final double MAX_DISTANCE = 100.0; // 最大允许距离，超过则重置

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
  }

  @Override
  public void tick() {
    super.tick();

    // 4.分离客户端和服务端逻辑
    if (level().isClientSide) {
      tickClient(); // 客户端：根据同步的数据自己计算位置
    } else {
      tickServer(); // 服务端：只更新角度，不设置位置
    }
  }

  // 5.新增客户端tick逻辑，每个客户端独立计算物品位置，无网络延迟
  private void tickClient() {
    // 从同步数据中获取目标玩家UUID
    Optional<UUID> targetPlayerUUID = this.entityData.get(DATA_TARGET_PLAYER_UUID);
    // 如果没有目标玩家，则不渲染
    if (targetPlayerUUID.isEmpty()) {
      return;
    }
    // 获取目标玩家，倘若未获取到目标玩家或目标玩家死亡，则返回
    Player targetPlayer = level().getPlayerByUUID(targetPlayerUUID.get());
    if (targetPlayer == null || !targetPlayer.isAlive()) {
      return;
    }

    // 从同步数据中读取轨道数据，并将两个向量转成Vec3
    float radius =
        this.entityData.get(DATA_RADIUS)
            * DragonVisualScale.relativeTo(targetPlayer, DragonVisualScale.SCALE_AT_GROWTH_70);
    float speed = this.entityData.get(DATA_SPEED);

    Vector3f axisVector3f = this.entityData.get(DATA_AXIS);
    Vector3f startOffsetVector3f = this.entityData.get(DATA_START_OFFSET);
    Vec3 axis = new Vec3(axisVector3f.x, axisVector3f.y, axisVector3f.z);
    Vec3 startOffset =
        new Vec3(startOffsetVector3f.x, startOffsetVector3f.y, startOffsetVector3f.z);

    // 通过速度更新角度
    // 注意这里必须得用成员变量，倘若定义局部变量，那么在下一个tickClient方法执行时局部变量会被覆盖
    this.clientAngle += speed;
    if (this.clientAngle > Math.PI * 2) {
      this.clientAngle -= (float) (Math.PI * 2);
    }

    // 临时计算 - 这些变量每tick计算完就失去用处 - 局部变量
    Vec3 center = targetPlayer.position().add(new Vec3(0, targetPlayer.getEyeHeight() / 2, 0));
    Vec3 direction = rotateAroundAxis(startOffset, axis, this.clientAngle);
    Vec3 newPos =
        new Vec3(
            center.x + direction.x * radius,
            center.y + direction.y * radius,
            center.z + direction.z * radius);

    spawnTrailParticles();

    this.setPos(newPos.x, newPos.y, newPos.z);

    Vec3 tangent = axis.cross(direction);
    if (speed < 0.0F) {
      tangent = tangent.scale(-1.0);
    }
    if (tangent.lengthSqr() > 1.0E-12) {
      // newPos is the display origin. Using EYES here injects the display entity's eye-height
      // into an otherwise origin-relative target and can turn the icicle broadside on steep orbits.
      this.lookAt(EntityAnchorArgument.Anchor.FEET, newPos.add(tangent.normalize()));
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

  // 新增服务端tick逻辑，只检查玩家存活，不设置位置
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
      Vec3 resetPos = targetPlayer.position().add(0, -50, 0);
      this.setPosRaw(resetPos.x, resetPos.y, resetPos.z);

      // 可选：记录日志用于调试
      log.debug("重置展示实体位置，原距离: {}, 新位置: {}", distance, resetPos);
    }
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
