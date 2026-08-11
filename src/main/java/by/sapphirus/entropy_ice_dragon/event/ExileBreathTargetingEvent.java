package by.sapphirus.entropy_ice_dragon.event;

import by.dragonsurvivalteam.dragonsurvival.registry.DSAttributes;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyBreathCone;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/** Narrows only Dragon Survival applications of the exile breath effect. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class ExileBreathTargetingEvent {
  // Keep this multiplier aligned with entropy_exile_breath.json. The old height multiplier of 10
  // and 40-degree half-angle are reduced to 5 and 24 degrees respectively.
  private static final double RANGE_MULTIPLIER = 5.0;
  private static final double FULL_ANGLE_DEGREES = 48.0;

  private ExileBreathTargetingEvent() {}

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onEffectApplicable(MobEffectEvent.Applicable event) {
    MobEffectInstance effect = event.getEffectInstance();
    if (!effect.is(EIDEffects.EXILE_EFFECT)
        || !(event.getEffectSource() instanceof ServerPlayer caster)) {
      return;
    }

    double range = RANGE_MULTIPLIER * caster.getAttributeValue(DSAttributes.DRAGON_BREATH_RANGE);
    EntropyBreathCone cone = EntropyBreathCone.fromPlayer(caster, range, FULL_ANGLE_DEGREES);
    if (!cone.contains(event.getEntity().getEyePosition())) {
      event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }
  }
}
