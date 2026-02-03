package by.sapphirus.entropy_ice_dragon.attribute;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.registries.DeferredRegister;


public class EIDAttributes {
    // 添加自定义属性延迟注册器
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(BuiltInRegistries.ATTRIBUTE, Entropy_ice_dragon.MODID);

    // 注册“熵值”属性持有器
    public static final Holder<Attribute> ENTROPY = ATTRIBUTES.register("entropy",
            () -> new RangedAttribute(
                    "attributes.entropy_ice_dragon.entropy",
                    0,
                    0,
                    20
            )
    );
}
