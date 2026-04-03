package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyOrderMissileEntity;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class EntropyOrderMissileEffect extends MobEffect {
    public EntropyOrderMissileEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
        if (livingEntity instanceof Player player) {
            player.setData(EIDAttachments.ENTROPY_ORDER_MISSILE_AMPLIFIER, amplifier);
            Vec3 position = player.getEyePosition();
            Level level = player.level();
            EntropyOrderMissileEntity projectile =
                    new EntropyOrderMissileEntity(player, level, position.x, position.y, position.z);
            level.addFreshEntity(projectile);
        }
    }
}
