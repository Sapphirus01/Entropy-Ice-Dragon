package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attribute.EIDAttributes;
import by.sapphirus.entropy_ice_dragon.utils.BiomeUtil;
import by.sapphirus.entropy_ice_dragon.utils.EntityUtil;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class EntropyChangeEffect extends MobEffect {
  // 注册
  public EntropyChangeEffect(MobEffectCategory category, int color) {
    super(category, color);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    if (EntityUtil.entityIsNotPlayer(livingEntity)) {
      return false;
    }

    var player = EntityUtil.getPlayerFromLivingEntity(livingEntity);
    Optional<ResourceLocation> biomeResourceLocationOpt =
        livingEntity
            .level()
            .getBiome(livingEntity.blockPosition())
            .unwrapKey()
            .map(ResourceKey::location);

    double entropyIceCore =
        Optional.ofNullable(livingEntity.getAttribute(EIDAttributes.ENTROPY_ICE_CORE))
            .map(AttributeInstance::getValue)
            .orElse(0.);
    double entropyToOrder =
        Optional.ofNullable(livingEntity.getAttribute(EIDAttributes.ENTROPY_TO_ORDER))
            .map(AttributeInstance::getValue)
            .orElse(0.);
    var entropy = EntropyAttachmentHandler.getEntropy(player);

    // 缺陷 熵核凝冰
    applyEntropyIceCore(player, entropy, entropyIceCore);
    // 熵冰归序
    applyEntropyToOrder(player, entropy, entropyToOrder);
    // 熵变
    biomeResourceLocationOpt.ifPresent(
        biomeResourceLocation -> increaseEntropy(player, biomeResourceLocation, entropyToOrder));
    return true;
  }

  private void applyEntropyIceCore(Player player, double entropy, double entropyIceCore) {
    if (entropy > entropyIceCore) {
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

  private void increaseEntropy(
      Player player, ResourceLocation biomeResourceLocation, double entropyToOrder) {
    if (BiomeUtil.isTropicalBiome(biomeResourceLocation)) {
      increaseEntropyInTropicalBiome(player, entropyToOrder);
    }
    if (BiomeUtil.isPolarBiome(biomeResourceLocation)) {
      increaseEntropyInPolarBiome(player);
    }
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return duration % 20 == 0;
  }

  // 热带群系熵增
  public void increaseEntropyInTropicalBiome(Player player, double entropyToOrder) {
    double deltaEntropy = 0.1 - 0.02 * entropyToOrder;
    EntropyAttachmentHandler.addEntropy(player, deltaEntropy);
  }

  // 寒带群系熵减
  public void increaseEntropyInPolarBiome(Player player) {
    double deltaEntropy = -0.1;
    EntropyAttachmentHandler.addEntropy(player, deltaEntropy);
  }
}
