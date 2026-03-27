package by.sapphirus.entropy_ice_dragon.entity.custom;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;
// 构建思路与OrbitingEntropyIcicleItemDisplayEntity类似，可参考那个类
public class OrbitingEntropyIceScaleItemDisplayEntity extends Display.ItemDisplay {
    private UUID targetPlayerUUID;
    private Vec3 center;
    private Vec3 axis;
    private Vec3 startOffset;
    private double radius;
    private double angle;
    private double speed;
    private double yOffset;

    public OrbitingEntropyIceScaleItemDisplayEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide && this.targetPlayerUUID != null) {
            Player targetPlayer = level().getPlayerByUUID(this.targetPlayerUUID);
            if (targetPlayer == null || !targetPlayer.isAlive()) {
                this.discard();
                return;
            }

            this.center = targetPlayer.position().add(new Vec3(0, 0.5, 0));
            this.angle += this.speed;
            if (this.angle > Math.PI * 2) {
                this.angle -= Math.PI * 2;
            }
            this.yOffset += this.speed * 3;
            if (this.yOffset > Math.PI * 2) {
                this.yOffset -= Math.PI * 2;
            }

            Vec3 direction = rotateAroundAxis(this.startOffset, this.axis, this.angle).normalize();

            this.setPos(this.center.x + direction.x * this.radius, this.center.y + direction.y * this.radius, this.center.z + direction.z * this.radius);
            this.lookAt(EntityAnchorArgument.Anchor.EYES, center);
        }
    }

    public void setTargetPlayer(Player player) {
        this.targetPlayerUUID = player.getUUID();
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
    }

    private Vec3 rotateAroundAxis(Vec3 v, Vec3 axis, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        Vec3 cross = axis.cross(v);
        Vec3 rotatePerp = v.scale(cos).add(cross.scale(sin));

        Vec3 yOffset = new Vec3(0, Math.sin(this.yOffset), 0).scale(0.5).add(new Vec3(0, -0.5, 0));
        return rotatePerp.add(yOffset);
    }
}
