package by.sapphirus.entropy_ice_dragon.entity.custom;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

// 构建思路与OrbitingEntropyIcicleItemDisplayEntity类似，可参考那个类
public class OrbitingEntropyIceScaleItemDisplayEntity extends Display.ItemDisplay {

  // 标序号的是消除延迟的客户端同步设置，它将“在每一tick服务端计算位置，设置位置，服务端把位置同步给客户端”的工作流改为“服务端将轨道参数同步给客户端，在每一tick客户端计算位置，设置位置”，有效消除了网络延迟
  // 1.添加Entity Data字段，这些字段会通过网络同步到所有的客户端，客户端通过唯一ID获取字段对应值
  // 存储目标玩家的UUID
  private static final EntityDataAccessor<Optional<UUID>> DATA_TARGET_PLAYER_UUID =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.OPTIONAL_UUID);
  // 存储轨道半径
  private static final EntityDataAccessor<Float> DATA_RADIUS =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.FLOAT);
  // 存储旋转速度
  private static final EntityDataAccessor<Float> DATA_SPEED =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.FLOAT);
  // 存储旋转轴向量(mc只提供了vector3f的序列化器)
  private static final EntityDataAccessor<Vector3f> DATA_AXIS =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.VECTOR3);
  // 存储起始方向向量
  private static final EntityDataAccessor<Vector3f> DATA_START_OFFSET =
      SynchedEntityData.defineId(
          OrbitingEntropyIceScaleItemDisplayEntity.class, EntityDataSerializers.VECTOR3);

  // 固定参数 - 每次生成物品展示实体后这些变量都会固定 - 成员变量 -> 局部变量
  private UUID targetPlayerUUID;
  private Vec3 axis;
  private Vec3 startOffset;
  private double radius;
  private double speed;

  // 累加状态 - 这些变量每tick都会增加 - 成员变量
  // 2.添加客户端独立计算用的变量
  private float clientAngle = 0; // 当前角度
  private float clientYOffset = 0;

  public OrbitingEntropyIceScaleItemDisplayEntity(EntityType<?> entityType, Level level) {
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
    Optional<UUID> targetUUID = this.entityData.get(DATA_TARGET_PLAYER_UUID);
    // 如果没有目标玩家，则不渲染
    if (targetUUID.isEmpty()) {
      return;
    }
    // 获取目标玩家，倘若未获取到目标玩家或目标玩家死亡，则返回
    Player targetPlayer = level().getPlayerByUUID(targetUUID.get());
    if (targetPlayer == null || !targetPlayer.isAlive()) {
      return;
    }

    // 从同步数据中读取轨道数据，并将两个向量转成Vec3
    float radius = this.entityData.get(DATA_RADIUS);
    float speed = this.entityData.get(DATA_SPEED);

    Vector3f axisVector3f = this.entityData.get(DATA_AXIS);
    Vector3f startOffsetVector3f = this.entityData.get(DATA_START_OFFSET);
    Vec3 axis = new Vec3(axisVector3f.x, axisVector3f.y, axisVector3f.z);
    Vec3 startOffset =
        new Vec3(startOffsetVector3f.x, startOffsetVector3f.y, startOffsetVector3f.z);

    // 通过速度更新角度
    // 注意这里必须得用成员变量，倘若定义局部变量，那么在下一个tickClient方法执行时局部变量会被覆盖
    this.clientAngle += speed;
    if (clientAngle > Math.PI * 2) {
      clientAngle -= (float) (Math.PI * 2);
    }

    this.clientYOffset += speed;
    if (this.clientYOffset > Math.PI * 2 * 0.7) {
      this.clientYOffset -= (float) (Math.PI * 2);
    }

    // 临时计算 - 这些变量每tick计算完就失去用处 - 局部变量
    Vec3 center = targetPlayer.position().add(new Vec3(0, 0.5, 0));
    Vec3 direction = rotateAroundAxis(startOffset, axis, this.clientAngle, this.clientYOffset);
    Vec3 newPos =
        new Vec3(
            center.x + direction.x * radius,
            center.y + direction.y * radius,
            center.z + direction.z * radius);

    this.setPosRaw(newPos.x, newPos.y, newPos.z);
    this.setBoundingBox(this.makeBoundingBox());

    this.lookAt(EntityAnchorArgument.Anchor.EYES, center);
  }

  // 6.新增服务端tick逻辑，只检查玩家存活，不设置位置
  private void tickServer() {
    if (this.targetPlayerUUID != null) {
      Player targetPlayer = level().getPlayerByUUID(this.targetPlayerUUID);

      if (targetPlayer == null || !targetPlayer.isAlive()) {
        this.discard();
        return;
      }
    }
  }

  public void setTargetPlayer(Player player) {
    this.targetPlayerUUID = player.getUUID();

    // 7.修改setTargetPlayer方法，设置目标玩家，并同步到客户端
    if (!level().isClientSide) {
      this.entityData.set(DATA_TARGET_PLAYER_UUID, Optional.of(player.getUUID()));
    }
  }

  public void setDisplayItem(ItemStack itemStack) {
    this.getSlot(0).set(itemStack);
  }

  public Vec3 getStartOffset() {
    return this.startOffset;
  }

  public void setOrbit(Vec3 axis, Vec3 startOffset, double radius, double speed) {
    this.axis = axis;
    this.startOffset = startOffset;
    this.radius = radius;
    this.speed = speed;
    // 8.修改setOrbit方法，设置轨道参数，并同步到客户端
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

  private Vec3 rotateAroundAxis(Vec3 v, Vec3 axis, double angle, float yOffset) {
    double cos = Math.cos(angle);
    double sin = Math.sin(angle);

    Vec3 cross = axis.cross(v);
    Vec3 rotatePerp = v.scale(cos).add(cross.scale(sin));

    Vec3 yOffsetVec3 = new Vec3(0, Math.sin(yOffset), 0).scale(0.3).add(new Vec3(0, -0.35, 0));
    return rotatePerp.add(yOffsetVec3);
  }
}
