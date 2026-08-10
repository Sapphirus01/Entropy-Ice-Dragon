package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class EntropyIceCondensationEffect extends MobEffect {
  public EntropyIceCondensationEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
    // 消耗3层熵冰效果；验证失败时不改变当前层数。
    if (!EntropyIceStackService.consumeStacks(livingEntity, 3)) {
      return;
    }

    // 生成1d(技能等级 + 1)个熵冰锥
    int count = ThreadLocalRandom.current().nextInt(2 + amplifier) + 1;
    if (livingEntity instanceof Player player) {
      player.addItem(new ItemStack(EIDItems.ENTROPY_ICICLE.get(), count));
    }
  }
}
