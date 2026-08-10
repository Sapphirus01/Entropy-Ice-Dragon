package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.entity.custom.EntropyOrderMissileEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class EntropyOrderMissileEffect extends MobEffect {
  public EntropyOrderMissileEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
    if (livingEntity instanceof ServerPlayer player) {
      ServerLevel level = player.serverLevel();
      Vec3 position = player.getEyePosition();
      double entropySnapshot = EntropyAttachmentHandler.getEntropy(player);
      EntropyOrderMissileEntity projectile =
          new EntropyOrderMissileEntity(
              player, level, position.x, position.y, position.z, amplifier, entropySnapshot);
      level.addFreshEntity(projectile);
    }
  }
}
