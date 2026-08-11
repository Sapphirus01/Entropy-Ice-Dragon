package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingMirrorImageItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import by.sapphirus.entropy_ice_dragon.service.EntropyReverseScaleService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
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
    if (!(livingEntity instanceof ServerPlayer player)
        || EntropyReverseScaleService.isRestoring(player)) {
      return;
    }

    // The persisted ID is legacy-named, but new values use actual stack counts.
    int stacks = EntropyIceStackService.getStacks(player);
    player.setData(EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER, stacks);
    EntropyIceStackService.clearStacks(player);
    rebuildDisplays(player);
  }

  public static void restoreFromSnapshot(ServerPlayer player, int storedStacks) {
    player.setData(
        EIDAttachments.ENTROPY_ICE_TIMELINE_ENTROPY_ICE_AMPLIFIER, Math.max(0, storedStacks));
    rebuildDisplays(player);
  }

  public static void rebuildDisplays(ServerPlayer player) {
    OrbitingMirrorImageItemDisplayManager manager =
        OrbitingMirrorImageItemDisplayManager.getInstance();
    manager.destroyAllForPlayer(player.getUUID());

    double angle = Math.PI / 2;
    for (int i = 1; i <= 4; i++) {
      Vec3 startOffset =
          new Vec3(1, 0, 0)
              .scale(Math.sin(angle * i))
              .add(new Vec3(0, 0, 1).scale(Math.cos(angle * i)))
              .normalize();
      manager.createOrbitingItem(
          player,
          player.serverLevel(),
          EIDItems.ENTROPY_ICICLE.get().getDefaultInstance(),
          startOffset,
          0.64 * Math.sqrt(player.getScale()),
          0.08);
    }
  }
}
