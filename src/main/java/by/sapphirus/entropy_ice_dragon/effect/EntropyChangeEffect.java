package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attribute.EIDAttributes;
import by.sapphirus.entropy_ice_dragon.utils.BiomeUtil;
import by.sapphirus.entropy_ice_dragon.utils.EntityUtil;
import java.util.Optional;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

public class EntropyChangeEffect extends MobEffect {
  private static final double HOT_BIOME_ENTROPY_CHANGE = 0.1;
  private static final double EXTREME_HEAT_ENTROPY_CHANGE = 0.2;
  private static final double COLD_BIOME_ENTROPY_CHANGE = -0.1;
  private static final double BLUE_ICE_ENTROPY_CHANGE = -0.2;
  private static final double ENTROPY_TO_ORDER_REDUCTION_PER_LEVEL = 0.02;

  // 注册
  public EntropyChangeEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    if (livingEntity.level().isClientSide || EntityUtil.entityIsNotPlayer(livingEntity)) {
      return false;
    }

    var player = EntityUtil.getPlayerFromLivingEntity(livingEntity);
    double entropyToOrder =
        Optional.ofNullable(livingEntity.getAttribute(EIDAttributes.ENTROPY_TO_ORDER))
            .map(AttributeInstance::getValue)
            .orElse(0.);
    var entropy = EntropyAttachmentHandler.getEntropy(player);

    // 缺陷 熵核凝冰
    applyEntropyIceCore(player);
    // 熵冰归序
    applyEntropyToOrder(player, entropy, entropyToOrder);
    // 熵变
    applyNaturalEntropyChange(player, entropyToOrder);
    return true;
  }

  private void applyEntropyIceCore(Player player) {
    double coreThreshold = EntropyAttachmentHandler.getCoreThreshold(player);
    if (EntropyAttachmentHandler.isAbove(player, coreThreshold)) {
      player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false, false));
      player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 0, false, false, false));
      player.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 0, false, false, false));
    }
  }

  private void applyEntropyToOrder(Player player, double entropy, double entropyToOrder) {
    if (entropy < 6 && entropyToOrder > 0) {
      player.addEffect(
          new MobEffectInstance(
              MobEffects.DAMAGE_RESISTANCE, 200, (int) entropyToOrder - 1, false, false, false));
      player.addEffect(
          new MobEffectInstance(
              MobEffects.DAMAGE_BOOST, 200, (int) entropyToOrder - 1, false, false, false));
    }
  }

  private void applyNaturalEntropyChange(Player player, double entropyToOrder) {
    double deltaEntropy = getNaturalEntropyDelta(player, entropyToOrder);
    if (deltaEntropy != 0.0) {
      EntropyAttachmentHandler.addEntropy(player, deltaEntropy);
    }
  }

  private double getNaturalEntropyDelta(Player player, double entropyToOrder) {
    Level level = player.level();
    if (level.dimension().equals(Level.NETHER)) {
      return reducePositiveEntropyChange(EXTREME_HEAT_ENTROPY_CHANGE, entropyToOrder);
    }
    if (level.dimension().equals(Level.END)) {
      return COLD_BIOME_ENTROPY_CHANGE;
    }
    if (player.isInLava() || player.isOnFire()) {
      return reducePositiveEntropyChange(EXTREME_HEAT_ENTROPY_CHANGE, entropyToOrder);
    }
    if (level.getBlockState(player.getBlockPosBelowThatAffectsMyMovement()).is(Blocks.BLUE_ICE)) {
      return BLUE_ICE_ENTROPY_CHANGE;
    }

    return switch (BiomeUtil.classifyClimate(level.getBiome(player.blockPosition()).value())) {
      case HOT -> reducePositiveEntropyChange(HOT_BIOME_ENTROPY_CHANGE, entropyToOrder);
      case COLD -> COLD_BIOME_ENTROPY_CHANGE;
      case TEMPERATE -> 0.0;
    };
  }

  private double reducePositiveEntropyChange(double baseChange, double entropyToOrder) {
    return Math.max(0.0, baseChange - ENTROPY_TO_ORDER_REDUCTION_PER_LEVEL * entropyToOrder);
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return duration % 20 == 0;
  }
}
