package by.sapphirus.entropy_ice_dragon.attachment;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class EIDAttachments {
    // 添加自定义附件注册器
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Entropy_ice_dragon.MODID);

    // 定义附件类型并注册
    public static final Supplier<AttachmentType<Double>> ENTROPY = ATTACHMENT_TYPES.register(
            "entropy",() -> AttachmentType.builder(() -> 0.0).serialize(Codec.DOUBLE).sync(ByteBufCodecs.DOUBLE).build());

    // 注册事件线路
    public static void register(IEventBus eventBus) {
        ATTACHMENT_TYPES.register(eventBus);
    }
}
