package by.sapphirus.entropy_ice_dragon.effect;

import static by.sapphirus.entropy_ice_dragon.utils.EntityUtil.getPlayerFromLivingEntity;
import static by.sapphirus.entropy_ice_dragon.utils.EntityUtil.livingEntityIsNotPlayer;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingMirrorImageItemDisplayEntity;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingMirrorImageItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import java.util.Objects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class TimelineEffect extends MobEffect {
  public TimelineEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }

  @Override
  public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
    if (livingEntityIsNotPlayer(livingEntity)) {
      return;
    }
    Player player = getPlayerFromLivingEntity(livingEntity);

    double angle = Math.PI / 2;
    for (int i = 1; i <= 4; i++) {
      Vec3 startOffset =
          new Vec3(1, 0, 0)
              .scale(Math.sin(angle * i))
              .add(new Vec3(0, 0, 1).scale(Math.cos(angle * i)))
              .normalize();
      OrbitingMirrorImageItemDisplayEntity display =
          OrbitingMirrorImageItemDisplayManager.getInstance()
              .createOrbitingItem(
                  player,
                  Objects.requireNonNull(player.getServer()).getLevel(player.level().dimension()),
                  EIDItems.ENTROPY_ICICLE.get().getDefaultInstance(),
                  startOffset,
                  0.64 * Math.sqrt(player.getScale()),
                  0.08);
    }

    // 从玩家身上的“熵冰”效果获取等级
    MobEffectInstance entropy_ice = player.getEffect(EIDEffects.ENTROPY_ICE_EFFECT);
    if (entropy_ice != null) {
      player.setData(
          EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER, entropy_ice.getAmplifier());
    } else {
      player.setData(EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER, 0);
    }
    // 清除“熵冰”效果
    player.removeEffect(EIDEffects.ENTROPY_ICE_EFFECT);
  }
}
