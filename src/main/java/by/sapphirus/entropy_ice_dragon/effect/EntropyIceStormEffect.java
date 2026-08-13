package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.service.EntropyIceStormService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

public class EntropyIceStormEffect extends MobEffect {
  public EntropyIceStormEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    if (livingEntity instanceof ServerPlayer player) {
      EntropyIceStormService.applyDamagePulse(player, amplifier);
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
    if (livingEntity instanceof ServerPlayer player) {
      EntropyIceStormService.onEffectStarted(player, amplifier);
    }
  }

  public static void restoreFromSnapshot(
      ServerPlayer player,
      int storedStacks,
      boolean stormOnAttack,
      boolean chaosEnabled,
      int attackCooldownTicks) {
    EntropyIceStormService.restoreFromSnapshot(
        player, storedStacks, stormOnAttack, chaosEnabled, attackCooldownTicks);
  }

  public static void rebuildDisplays(ServerPlayer player) {
    EntropyIceStormService.reconcileDisplays(player);
  }
}
