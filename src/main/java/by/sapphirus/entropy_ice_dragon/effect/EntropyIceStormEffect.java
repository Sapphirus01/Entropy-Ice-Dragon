package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

public class EntropyIceStormEffect extends MobEffect {
  public EntropyIceStormEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    if (livingEntity instanceof Player player) {
      player.setData(EIDAttachments.EID_ONATTACK, true);
      DamageSource damageSource =
          new DamageSource(
              player
                  .registryAccess()
                  .registryOrThrow(Registries.DAMAGE_TYPE)
                  .getHolderOrThrow(EIDDamageTypes.ENTROPY_ICE_STORM));

      // 以实体为中心，边长为 2*radius 的立方体区域
      AABB area = player.getBoundingBox().inflate(5);
      // 获取实体列表(要排除的实体, 搜索区域, 过滤条件)
      List<Entity> entityList =
          player
              .level()
              .getEntities(
                  player,
                  area,
                  entity -> {
                    return entity instanceof LivingEntity; // 只保留活的实体
                  });

      // foreach 在 Java 中的写法 (in => :)
      for (Entity entity : entityList) {
        entity.hurt(damageSource, 10);
      }
    }
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return duration % 20 == 0;
  }

  // 开始时消耗所有熵冰层数，并将熵冰层数存入计数器内
  @Override
  public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
    if (!livingEntity.hasEffect(EIDEffects.ENTROPYICE_EFFECT)) {
      return;
    }
    if (livingEntity instanceof Player player) {
      int count = player.getEffect(EIDEffects.ENTROPYICE_EFFECT).getAmplifier() + 1;
      player.setData(EIDAttachments.EID_ENTROPYICE_COUNT, count);
      player.removeEffect(EIDEffects.ENTROPYICE_EFFECT);
    }
  }
}
