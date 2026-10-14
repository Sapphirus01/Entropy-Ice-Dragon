package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyCoreService;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Owns core fatigue and weakness without removing or replacing external vanilla effects. */
public final class EntropyCoreStrainEffect extends MobEffect {
  private static final ResourceLocation ATTACK_MODIFIER =
      Entropy_ice_dragon.addonId("core_strain_attack");
  private static final ResourceLocation MINING_MODIFIER =
      Entropy_ice_dragon.addonId("core_strain_mining");

  public EntropyCoreStrainEffect(MobEffectCategory category, int color) {
    super(category, color);
    addAttributeModifier(
        Attributes.ATTACK_DAMAGE,
        ATTACK_MODIFIER,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
        amplifier -> 0.0);
    addAttributeModifier(
        Attributes.BLOCK_BREAK_SPEED,
        MINING_MODIFIER,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
        amplifier -> 0.0);
  }

  @Override
  public boolean applyEffectTick(LivingEntity entity, int amplifier) {
    if (entity instanceof ServerPlayer player) {
      if (!EntropyCoreService.isActive(player)
          || player.hasEffect(EIDEffects.CORE_STABILITY_EFFECT)
          || EntropyCoreService.getPressure(player) <= 0.0) {
        return false;
      }
      EntropyCoreService.applyStrainDamage(player);
    }
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }

  public static void clearModifiers(Player player) {
    AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
    if (attack != null) {
      attack.removeModifier(ATTACK_MODIFIER);
    }
    AttributeInstance mining = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
    if (mining != null) {
      mining.removeModifier(MINING_MODIFIER);
    }
  }

  /** Registered zero modifiers retain vanilla removal bookkeeping; pressure supplies the value. */
  public static void updateModifiers(Player player, double pressure) {
    double normalized = Math.round(Math.clamp(pressure, 0.0, 1.0) * 1000.0) / 1000.0;
    updateModifier(
        player.getAttribute(Attributes.ATTACK_DAMAGE), ATTACK_MODIFIER, -0.30 * normalized);
    updateModifier(
        player.getAttribute(Attributes.BLOCK_BREAK_SPEED), MINING_MODIFIER, -0.45 * normalized);
  }

  private static void updateModifier(
      AttributeInstance attribute, ResourceLocation id, double amount) {
    if (attribute == null) {
      return;
    }
    var modifier =
        new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    if (!modifier.equals(attribute.getModifier(id))) {
      attribute.removeModifier(id);
      attribute.addTransientModifier(modifier);
    }
  }
}
