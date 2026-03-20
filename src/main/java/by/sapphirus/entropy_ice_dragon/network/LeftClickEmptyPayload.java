package by.sapphirus.entropy_ice_dragon.network;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.event.EntropyIceStormEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LeftClickEmptyPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<LeftClickEmptyPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "left_click_empty"));

    public static final StreamCodec<FriendlyByteBuf, LeftClickEmptyPayload> STREAM_CODEC =
            StreamCodec.ofMember(LeftClickEmptyPayload::write, LeftClickEmptyPayload::new);

    public LeftClickEmptyPayload(FriendlyByteBuf buf) {
        this();
    }

    private void write(FriendlyByteBuf buf) {
        // 不需要写入任何数据
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LeftClickEmptyPayload payload, IPayloadContext context) {
        // 在服务端执行
        context.enqueueWork(() -> {
            if (context.player() instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                EntropyIceStormEvent.onServerLeftClickEmpty(serverPlayer);
            }
        });
    }
}