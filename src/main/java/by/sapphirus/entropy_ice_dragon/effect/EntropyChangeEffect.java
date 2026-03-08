package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attribute.EIDAttributes;
import by.sapphirus.entropy_ice_dragon.utils.BiomeUtil;
import by.sapphirus.entropy_ice_dragon.utils.EntityUtil;
import java.util.Objects;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

@Slf4j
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
    try (var level = livingEntity.level()) {
      // 通过方块网格位置获取玩家群系存入群系持有器中
      var biomeHolder = level.getBiome(livingEntity.blockPosition());

      Optional<ResourceLocation> biomeResourceLocationOpt =
          biomeHolder.unwrapKey().map(ResourceKey::location);
      double entropyIceCore =
          Objects.requireNonNull(livingEntity.getAttribute(EIDAttributes.ENTROPY_ICE_CORE))
              .getValue();
      double entropyToOrder =
          Objects.requireNonNull(livingEntity.getAttribute(EIDAttributes.ENTROPY_TO_ORDER))
              .getValue();

      // 缺陷 熵核凝冰
      applyEntropyIceCore(player, entropyIceCore);
      // 熵冰归序
      applyEntropyToOrder(player, entropyToOrder);
      // 熵变
      biomeResourceLocationOpt.ifPresent(
          biomeResourceLocation -> increaseEntropy(player, biomeResourceLocation, entropyToOrder));
      return true;
    } catch (Exception e) {
      log.error("Error retrieving biome from level, won't apply the effect.", e);
      return false;
    }
  }

  private void applyEntropyIceCore(Player player, double entropyIceCore) {
    if (EntropyAttachmentHandler.getEntropy(player) > entropyIceCore) {
      player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false, false));
      player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 0, false, false, false));
      player.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 0, false, false, false));
    }
  }

  private void applyEntropyToOrder(Player player, double entropyToOrder) {
    if (EntropyAttachmentHandler.getEntropy(player) < 6 && entropyToOrder > 0) {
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
    return duration % 40 == 0;
  }

  // 热带群系熵增
  public void increaseEntropyInTropicalBiome(Player player, double entropyToOrder) {
    double deltaEntropy = 0.2 - 0.04 * entropyToOrder;
    EntropyAttachmentHandler.addEntropy(player, deltaEntropy);
  }

  // 寒带群系熵减
  public void increaseEntropyInPolarBiome(Player player) {
    double deltaEntropy = -0.2;
    EntropyAttachmentHandler.addEntropy(player, deltaEntropy);
  }
}
