package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.particle.EIDParticles;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class EntropyReductionAreaEffect extends MobEffect {
  public EntropyReductionAreaEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    // Level.addParticle only has a rendering implementation on the logical client.
    if (!livingEntity.level().isClientSide) {
      return false;
    }

    Vec3 pos = new Vec3(livingEntity.getX(), livingEntity.getY(), livingEntity.getZ());

    int radius = 8 + 4 * amplifier;

    double offsetX = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.5;
    double offsetY = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.5;
    double offsetZ = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.5;

    // 遍历一个球，生成球状范围粒子效果
    for (double i = 0; i < 360; i += 30) { // 遍历偏航角
      for (double j = 0; j < 360; j += 30) { // 遍历俯仰角
        for (double k = 2.5;
            k < radius;
            k += Math.sqrt((double) radius / k)) { // 遍历半径，步长设为遍历半径的反比，让粒子分布更均匀
          // 在角度处引入随机数，防止生成线状粒子束，使效果更自然
          livingEntity
              .level()
              .addParticle(
                  EIDParticles.FADE_IN_SNOWFLAKE.get(),
                  pos.x
                      + k
                          * Math.cos(
                              Math.toRadians(
                                  j + (ThreadLocalRandom.current().nextDouble() - 0.5) * 20))
                          * Math.sin(
                              Math.toRadians(
                                  i + (ThreadLocalRandom.current().nextDouble() - 0.5) * 20)),
                  pos.y
                      + k
                          * Math.sin(
                              Math.toRadians(
                                  j + (ThreadLocalRandom.current().nextDouble() - 0.5) * 20)),
                  pos.z
                      + k
                          * Math.cos(
                              Math.toRadians(
                                  j + (ThreadLocalRandom.current().nextDouble() - 0.5) * 20))
                          * Math.cos(
                              Math.toRadians(
                                  i + (ThreadLocalRandom.current().nextDouble() - 0.5) * 20)),
                  offsetX,
                  offsetY,
                  offsetZ);
        }
      }
    }

    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return duration % 10 == 0;
  }

  @Override
  public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {}
}
