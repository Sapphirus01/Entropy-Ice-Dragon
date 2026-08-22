package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.sound.EIDSoundscapes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/** Drives the start and low-volume ambient sounds for an exile-breath channel session. */
public final class EntropyExileBreathControlEffect extends MobEffect {
  private static final int AMBIENT_INTERVAL_TICKS = 20;

  public EntropyExileBreathControlEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
    if (livingEntity instanceof ServerPlayer player) {
      EIDSoundscapes.playExileBreathStart(player.serverLevel(), player.position());
    }
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    if (livingEntity instanceof ServerPlayer player
        && player.tickCount % AMBIENT_INTERVAL_TICKS == 0) {
      EIDSoundscapes.playExileBreathAmbient(player.serverLevel(), player.position());
    }
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }
}
