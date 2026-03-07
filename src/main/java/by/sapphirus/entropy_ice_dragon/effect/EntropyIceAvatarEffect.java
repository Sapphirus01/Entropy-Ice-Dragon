package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class EntropyIceAvatarEffect extends MobEffect {

  public EntropyIceAvatarEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
      if (!(livingEntity instanceof Player player)) {
          return false;
      }
    MobEffectInstance entropyice = player.getEffect(EIDEffects.ENTROPYICE_EFFECT);
    // 如果熵冰效果实例不为空则获得其等级
    if (entropyice != null) {
      player.setData(EIDAttachments.STORAGE_LEVEL, entropyice.getAmplifier() + 1);
    } else {
      player.setData(EIDAttachments.STORAGE_LEVEL, 0);
    }
    // 给予熵冰效果
    livingEntity.addEffect(new MobEffectInstance(EIDEffects.ENTROPYICE_EFFECT, -1, player.getData(EIDAttachments.STORAGE_LEVEL)));
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return duration % 120 - ((amplifier) * 20) == 0;
  }
}
