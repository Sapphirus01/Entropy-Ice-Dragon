package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.utils.EntityUtil;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

public class EntropyIceAvatarEffect extends MobEffect {

  public EntropyIceAvatarEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int ignored) {
    if (livingEntity.level().isClientSide || EntityUtil.entityIsNotPlayer(livingEntity)) {
      return false;
    }

    var player = EntityUtil.getPlayerFromLivingEntity(livingEntity);
    int stacks = EntropyIceStackService.addStacks(player, 1);
    player.setData(EIDAttachments.ENTROPY_ICE_AVATAR_ENTROPY_ICE_AMPLIFIER, stacks);
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return duration % 120 - ((amplifier) * 20) == 0;
  }
}
