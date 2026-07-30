package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIcicleItemDisplayEntity;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIcicleItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class EntropyIceStormEffect extends MobEffect {
  public EntropyIceStormEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    if (livingEntity instanceof Player player) {
      player.setData(EIDAttachments.ENTROPY_ICE_STORM_ONATTACK, true);

      // 延迟获取 DamageSource，在效果生效时才获取
      Holder<DamageType> entropyIceStormDamageTypeHolder =
          player
              .registryAccess()
              .registryOrThrow(Registries.DAMAGE_TYPE)
              .getHolderOrThrow(EIDDamageTypes.ENTROPY_ICE_STORM);
      DamageSource entropyIceStormDamageSource = new DamageSource(entropyIceStormDamageTypeHolder);

      // 以实体为中心，边长为 2*radius 的立方体区域
      AABB area = player.getBoundingBox().inflate(7 * Math.sqrt(player.getScale()));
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
        entity.hurt(entropyIceStormDamageSource, 5 * player.getScale());
        // 击退实体 (使用setDeltaMovement来平滑过渡)
        Vec3 knockback = entity.position().subtract(livingEntity.position()).normalize().scale(0.5);
        entity.setDeltaMovement(knockback);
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
    if (livingEntity instanceof Player player) {
      for (int i = 0; i < 13; i++) {
        int radiusOffset = ThreadLocalRandom.current().nextInt(-3, 3);
        OrbitingEntropyIcicleItemDisplayEntity display =
            OrbitingEntropyIcicleItemDisplayManager.getInstance()
                .createRandomOrbitingItem(
                    player,
                    Objects.requireNonNull(player.getServer()).getLevel(player.level().dimension()),
                    EIDItems.ENTROPY_ICICLE.get().getDefaultInstance(),
                    (7 + radiusOffset) * Math.sqrt(player.getScale()),
                    0.2);
      }

      if (player.hasEffect(EIDEffects.ENTROPY_ICE_EFFECT)) {
        int count = player.getEffect(EIDEffects.ENTROPY_ICE_EFFECT).getAmplifier() + 1;
        player.setData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT, count);
        player.removeEffect(EIDEffects.ENTROPY_ICE_EFFECT);
      } else {
        player.setData(EIDAttachments.ENTROPY_ICE_STORM_ENTROPY_ICE_COUNT, 0);
      }
    }
  }
}
