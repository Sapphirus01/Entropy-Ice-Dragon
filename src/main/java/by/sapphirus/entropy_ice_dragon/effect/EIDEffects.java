package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class EIDEffects {
    // 添加效果延迟注册器

    // MOB_EFFECTS - 状态效果的延迟注册器
    // 使用DeferredRegister机制延迟注册，避免过早初始化
    // BuiltInRegistries.MOB_EFFECT: Minecraft原版的状态效果注册表
    // TutorialMod.MOD_ID: 使用模组ID确保注册到正确的命名空间
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, Entropy_ice_dragon.MODID);

    // 注册“时停”效果

    // TIMESTOP_EFFECT - "时停"状态效果的注册项
    // Holder: 包装注册结果，提供对注册对象的引用
    public static final Holder<MobEffect> TIMESTOP_EFFECT = MOB_EFFECTS.register("time_stop",
            // 使用lambda表达式提供MobEffect的构造逻辑（延迟执行）
            () -> new TimeStopEffect(  // 创建自定义的TimeStopEffect实例
                    MobEffectCategory.HARMFUL,  // 效果分类：（中性/正面/负面）
                    0x6495ED // 效果颜色：RGB颜色值
            )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.MOVEMENT_SPEED,  // 修改移动速度属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_stop"),
                            -10f,  // 修改值：减少100%移动速度
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL  // 操作类型：基于总值的百分比加成
                    )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.SNEAKING_SPEED,  // 修改潜行速度属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_stop"),
                            -10f,  // 修改值：减少100%潜行速度
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL  // 操作类型：基于总值的百分比加成
                    )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.ATTACK_DAMAGE,  // 修改攻击伤害属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_stop"),
                            -1f,  // 修改值：减少100%攻击伤害
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL  // 操作类型：基于总值的百分比加成
                    )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.JUMP_STRENGTH,  // 修改跳跃强度属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_stop"),
                            -1f,  // 修改值：减少100%跳跃强度
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL  // 操作类型：基于总值的百分比加成
                    )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.GRAVITY,  // 修改重力属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_stop"),
                            -1f,  // 修改值：减少100%重力
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL  // 操作类型：基于总值的百分比加成
                    )
    );

    // 注册“时缓”效果

    // TIMESLOW_EFFECT - "时缓"状态效果的注册项
    // Holder: 包装注册结果，提供对注册对象的引用
    public static final Holder<MobEffect> TIMESLOW_EFFECT = MOB_EFFECTS.register("time_slow",
            // 使用lambda表达式提供MobEffect的构造逻辑（延迟执行）
            () -> new TimeSlowEffect(  // 创建自定义的TimeSlowEffect实例
                    MobEffectCategory.HARMFUL,  // 效果分类：（中性/正面/负面）
                    0x6495ED // 效果颜色：RGB颜色值
            )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.MOVEMENT_SPEED,  // 修改移动速度属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"),
                            -0.15,  // 修改值：每级减少15%移动速度
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL // 操作类型：基于总值的百分比加成
                    )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.JUMP_STRENGTH,  // 修改跳跃强度属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"),
                            -0.15,  // 修改值：每级减少15%跳跃强度
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL  // 操作类型：基于总值的百分比加成
                    )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.ATTACK_SPEED,  // 修改攻击速度属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"),
                            -0.15,  // 修改值：每级减少15%攻击速度
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL  // 操作类型：基于总值的百分比加成
                    )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.BLOCK_BREAK_SPEED,  // 修改破坏方块速度属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"),
                            -0.15,  // 修改值：每级减少15%破坏方块速度
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL  // 操作类型：基于总值的百分比加成
                    )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.SNEAKING_SPEED,  // 修改潜行速度属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"),
                            -0.15,  // 修改值：每级减少15%潜行速度
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL  // 操作类型：基于总值的百分比加成
                    )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.SUBMERGED_MINING_SPEED,  // 修改水下挖掘速度属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "time_slow"),
                            -0.15,  // 修改值：每级减少15%水下挖掘速度
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL  // 操作类型：基于总值的百分比加成
                    )
    );

    // 注册“熵冰鳞”效果

    // EntropyIceScale_EFFECT - "熵冰鳞"状态效果的注册项
    // Holder: 包装注册结果，提供对注册对象的引用
    public static final Holder<MobEffect> ENTROPYICESCALE_EFFECT = MOB_EFFECTS.register("entropy_ice_scale",
            // 使用lambda表达式提供MobEffect的构造逻辑（延迟执行）
            () -> new EntropyIceScaleEffect(  // 创建自定义的EntropyIceScaleEffect实例
                    MobEffectCategory.BENEFICIAL,  // 效果分类：（中性/正面/负面）
                    0x6495ED // 效果颜色：RGB颜色值
            )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.ARMOR,  // 修改盔甲值属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "entropy_ice_scale"),
                            4,  // 修改值：每级增加4盔甲值
                            AttributeModifier.Operation.ADD_VALUE // 操作类型：加值
                    )
                    // 为效果添加属性修改器
                    .addAttributeModifier(
                            Attributes.ARMOR,  // 修改盔甲韧性属性
                            // 唯一标识符：使用模组ID和路径创建资源位置
                            ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "entropy_ice_scale"),
                            2,  // 修改值：每级增加2盔甲韧性
                            AttributeModifier.Operation.ADD_VALUE // 操作类型：加值
                    )
    );

    // 注册事件线路
    public static void register(IEventBus eventBus){
        MOB_EFFECTS.register(eventBus);
    }
}
