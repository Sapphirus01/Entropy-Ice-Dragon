package by.sapphirus.entropy_ice_dragon.effect;

import by.dragonsurvivalteam.dragonsurvival.registry.DSAttributes;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.service.EntropyExperienceMath;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

/** Marker effect for entropy balance law and coordinator for its conditional mana regeneration. */
public class EntropyBalanceLawEffect extends MobEffect {
  private static final int MANA_UPDATE_INTERVAL_TICKS = 10;
  private static final double MANA_BONUS_QUANTIZATION = 200.0;
  private static final ResourceLocation MANA_REGENERATION_MODIFIER_ID =
      Entropy_ice_dragon.addonId("entropy_balance_law_mana_regeneration");

  public EntropyBalanceLawEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
    if (!livingEntity.level().isClientSide && livingEntity instanceof Player player) {
      reconcileManaRegeneration(player);
    }
    return true;
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }

  public static boolean isEligible(Player player) {
    return player != null
        && player.hasEffect(EIDEffects.ENTROPY_BALANCE_LAW_EFFECT)
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  public static boolean isHighEntropyActive(Player player) {
    if (!isEligible(player)) {
      return false;
    }
    double entropy = EntropyAttachmentHandler.getEntropy(player);
    return EntropyExperienceMath.manaRegenerationBonus(entropy) > 0.0;
  }

  public static void reconcileManaRegeneration(Player player) {
    if (player.level().isClientSide) {
      return;
    }
    // Lifecycle cleanup must not wait for the numerical update interval.
    if (!player.isAlive() || player.isRemoved() || player.isSpectator() || !isEligible(player)) {
      removeManaRegenerationModifier(player);
      return;
    }
    if (player.tickCount % MANA_UPDATE_INTERVAL_TICKS != 0) {
      return;
    }
    AttributeInstance manaRegeneration = player.getAttribute(DSAttributes.MANA_REGENERATION);
    if (manaRegeneration == null) {
      return;
    }

    double bonus =
        Math.round(
                EntropyExperienceMath.manaRegenerationBonus(
                        EntropyAttachmentHandler.getEntropy(player))
                    * MANA_BONUS_QUANTIZATION)
            / MANA_BONUS_QUANTIZATION;
    if (bonus <= 0.0) {
      removeManaRegenerationModifier(player);
      return;
    }
    AttributeModifier modifier =
        new AttributeModifier(
            MANA_REGENERATION_MODIFIER_ID,
            bonus,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    if (!modifier.equals(manaRegeneration.getModifier(MANA_REGENERATION_MODIFIER_ID))) {
      manaRegeneration.removeModifier(MANA_REGENERATION_MODIFIER_ID);
      manaRegeneration.addTransientModifier(modifier);
    }
  }

  public static void removeManaRegenerationModifier(LivingEntity livingEntity) {
    if (livingEntity.level().isClientSide) {
      return;
    }
    AttributeInstance manaRegeneration = livingEntity.getAttribute(DSAttributes.MANA_REGENERATION);
    if (manaRegeneration != null
        && manaRegeneration.getModifier(MANA_REGENERATION_MODIFIER_ID) != null) {
      manaRegeneration.removeModifier(MANA_REGENERATION_MODIFIER_ID);
    }
  }
}
