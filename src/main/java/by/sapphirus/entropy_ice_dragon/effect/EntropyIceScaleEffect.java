package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIceScaleItemDisplayEntity;
import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIceScaleItemDisplayManager;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import java.util.Objects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class EntropyIceScaleEffect extends MobEffect {

  public EntropyIceScaleEffect(MobEffectCategory category, int color) {
    super(category, color);
    // 盔甲值
    this.addAttributeModifier(
        Attributes.ARMOR,
        Entropy_ice_dragon.addonId("entropy_ice_scale"),
        4,
        AttributeModifier.Operation.ADD_VALUE);
    // 盔甲韧性
    this.addAttributeModifier(
        Attributes.ARMOR_TOUGHNESS,
        Entropy_ice_dragon.addonId("entropy_ice_scale"),
        2,
        AttributeModifier.Operation.ADD_VALUE);
  }

  @Override
  public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
    return true;
  }

  // 判断是否在当前游戏刻应用效果
  // @param duration 效果剩余持续时间（刻）
  // @param amplifier 效果强度等级
  // @return boolean 是否在此刻应用效果
  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    // 始终返回true，表示每游戏刻都要调用applyEffectTick
    return true;
  }

  @Override
  public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
    if (!livingEntity.level().isClientSide && livingEntity instanceof Player player) {
      double angle = Math.PI * 2 / (amplifier + 1);
      for (int i = 1; i <= amplifier + 1; i++) {
        Vec3 startOffset =
            new Vec3(1, 0, 0)
                .scale(Math.sin(angle * i))
                .add(new Vec3(0, 0, 1).scale(Math.cos(angle * i)))
                .normalize();
        OrbitingEntropyIceScaleItemDisplayEntity display =
            OrbitingEntropyIceScaleItemDisplayManager.getInstance()
                .createOrbitingItem(
                    player,
                    Objects.requireNonNull(player.getServer()).getLevel(player.level().dimension()),
                    EIDItems.ENTROPY_ICICLE.get().getDefaultInstance(),
                    startOffset,
                    3.2 * Math.sqrt(player.getScale()),
                    0.15,
                    angle * 0.7 * i);
      }

      player.setData(EIDAttachments.ENTROPY_ICE_SCALE_HEALTH, player.getHealth());
      player.setData(EIDAttachments.ENTROPY_ICE_SCALE_ABSORPTION, player.getAbsorptionAmount());
      player.setData(
          EIDAttachments.ENTROPY_ICE_SCALE_FOODLEVEL, player.getFoodData().getFoodLevel());
      player.setData(
          EIDAttachments.ENTROPY_ICE_SCALE_SATURATION, player.getFoodData().getSaturationLevel());
      player.setData(
          EIDAttachments.ENTROPY_ICE_SCALE_ENTROPY, EntropyAttachmentHandler.getEntropy(player));

      // 药水效果列表
      var effectInstances =
          player.getActiveEffects().stream()
              // 过滤掉“熵冰鳞”效果本身
              .filter(effect -> !(effect.getEffect().value() instanceof EntropyIceScaleEffect))
              // getActiveEffects()方法得到的效果实例都是浅拷贝（引用），是动态、实时的，不能用于“回溯”
              // new MobEffectInstance(效果持有器)方法得到的效果实例是深拷贝（复制），是静态的，可以用于“回溯”
              .map(MobEffectInstance::new)
              .toList();
      player.setData(EIDAttachments.ENTROPY_ICE_SCALE_MOBEFFECTINSTANCES, effectInstances);
    }
  }

  // “熵冰鳞”效果结束
  public void onEffectRemoveOrExpired(LivingEntity livingEntity) {
    if (!livingEntity.level().isClientSide && livingEntity instanceof Player player) {
      player.setHealth(player.getData(EIDAttachments.ENTROPY_ICE_SCALE_HEALTH));
      player.setAbsorptionAmount(player.getData(EIDAttachments.ENTROPY_ICE_SCALE_ABSORPTION));
      player.getFoodData().setFoodLevel(player.getData(EIDAttachments.ENTROPY_ICE_SCALE_FOODLEVEL));
      player
          .getFoodData()
          .setSaturation(player.getData(EIDAttachments.ENTROPY_ICE_SCALE_SATURATION));
      EntropyAttachmentHandler.setEntropy(
          player, player.getData(EIDAttachments.ENTROPY_ICE_SCALE_ENTROPY));

      // 设置药水效果
      player.getData(EIDAttachments.ENTROPY_ICE_SCALE_MOBEFFECTINSTANCES).stream()
          // 过滤掉“熵冰鳞”效果本身
          .filter(effect -> !(effect.getEffect().value() instanceof EntropyIceScaleEffect))
          .forEach(player::addEffect);

      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_HEALTH);
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_ABSORPTION);
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_FOODLEVEL);
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_SATURATION);
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_ENTROPY);
      player.removeData(EIDAttachments.ENTROPY_ICE_SCALE_MOBEFFECTINSTANCES);
    }
  }
}
