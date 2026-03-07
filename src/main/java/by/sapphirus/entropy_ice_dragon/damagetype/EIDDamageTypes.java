package by.sapphirus.entropy_ice_dragon.damagetype;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;

public class EIDDamageTypes {
    // 创建伤害类型的 ResourceKey
    public static final ResourceKey<DamageType> ENTROPY_ICE_AVATAR =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "entropy_ice_avatar")
            );
}