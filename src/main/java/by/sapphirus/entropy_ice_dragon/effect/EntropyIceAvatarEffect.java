package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.utils.EntityUtil;
import by.sapphirus.entropy_ice_dragon.utils.FunctionUtil;
import java.util.Optional;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

public class EntropyIceAvatarEffect extends MobEffect {

  public EntropyIceAvatarEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int ignored) {
    if (EntityUtil.entityIsNotPlayer(livingEntity)) {
      return false;
    }

    var player = EntityUtil.getPlayerFromLivingEntity(livingEntity);
    // 如果熵冰效果实例不为空则获得其等级
    var amplifier =
        Optional.ofNullable(player.getEffect(EIDEffects.ENTROPY_ICE_EFFECT))
            .map(MobEffectInstance::getAmplifier)
            .map(FunctionUtil::add1)
            .orElse(0);
    player.setData(EIDAttachments.ENTROPY_ICE_AVATAR_ENTROPY_ICE_AMPLIFIER, amplifier);
    // 给予熵冰效果
    livingEntity.addEffect(new MobEffectInstance(EIDEffects.ENTROPY_ICE_EFFECT, -1, amplifier));
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return duration % 120 - ((amplifier) * 20) == 0;
  }
}
