package by.sapphirus.entropy_ice_dragon.damagetype;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public class EIDDamageTypes {
  // 创建伤害类型的 ResourceKey
  // “熵冰化身”伤害类型
  public static final ResourceKey<DamageType> ENTROPY_ICE_AVATAR =
      ResourceKey.create(Registries.DAMAGE_TYPE, Entropy_ice_dragon.addonId("entropy_ice_avatar"));

  // “熵冰风暴”伤害类型
  public static final ResourceKey<DamageType> ENTROPY_ICE_STORM =
      ResourceKey.create(Registries.DAMAGE_TYPE, Entropy_ice_dragon.addonId("entropy_ice_storm"));

  // “熵序冰弹”伤害类型
  public static final ResourceKey<DamageType> ENTROPY_ORDER_MISSILE =
      ResourceKey.create(
          Registries.DAMAGE_TYPE, Entropy_ice_dragon.addonId("entropy_order_missile"));

  // “熵乱冰息”伤害类型
  public static final ResourceKey<DamageType> ENTROPY_CHAOS =
      ResourceKey.create(Registries.DAMAGE_TYPE, Entropy_ice_dragon.addonId("entropy_chaos"));

  // “熵冰领域”周期伤害类型
  public static final ResourceKey<DamageType> ENTROPY_ICE_AREA =
      ResourceKey.create(Registries.DAMAGE_TYPE, Entropy_ice_dragon.addonId("entropy_ice_area"));
}
