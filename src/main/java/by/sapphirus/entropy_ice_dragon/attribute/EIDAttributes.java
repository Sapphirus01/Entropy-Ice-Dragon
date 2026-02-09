package by.sapphirus.entropy_ice_dragon.attribute;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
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
            ).setSyncable(true)
    );
    // 注册“熵核凝冰”属性持有器
    public static final Holder<Attribute> ENTROPYICECORE = ATTRIBUTES.register("entropy_ice_core",
            () -> new RangedAttribute(
                    "attributes.entropy_ice_dragon.entropy_ice_core",
                    12,
                    12,
                    19
            ).setSyncable(true)
    );
    // 注册“熵冰归序”属性持有器
    public static final Holder<Attribute> ENTROPYTOORDER = ATTRIBUTES.register("entropy_to_order",
            () -> new RangedAttribute(
                    "attributes.entropy_ice_dragon.entropy_to_order",
                    1,
                    0,
                    4
            ).setSyncable(true)
    );

    // 注册事件线路
    public static void register(IEventBus eventBus) {
        ATTRIBUTES.register(eventBus);
    }

    // 添加属性
    @SubscribeEvent
    private static void modifyDefaultAttribute(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER,ENTROPY,0);
        event.add(EntityType.PLAYER,ENTROPYICECORE,12);
        event.add(EntityType.PLAYER,ENTROPYTOORDER,0);
    }
}
