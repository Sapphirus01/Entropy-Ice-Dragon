package by.sapphirus.entropy_ice_dragon.network;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Public visual phase only; another player's food inventory and prepaid mana stay private. */
public record EntropyBreathPhasePayload(int playerId, int ticks, double entropy)
    implements CustomPacketPayload {
  public static final Type<EntropyBreathPhasePayload> TYPE =
      new Type<>(Entropy_ice_dragon.addonId("entropy_breath_phase"));
  public static final StreamCodec<FriendlyByteBuf, EntropyBreathPhasePayload> STREAM_CODEC =
      StreamCodec.ofMember(EntropyBreathPhasePayload::write, EntropyBreathPhasePayload::new);

  private EntropyBreathPhasePayload(FriendlyByteBuf buffer) {
    this(buffer.readVarInt(), buffer.readVarInt(), buffer.readDouble());
  }

  private void write(FriendlyByteBuf buffer) {
    buffer.writeVarInt(playerId);
    buffer.writeVarInt(ticks);
    buffer.writeDouble(entropy);
  }

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  public static void handle(EntropyBreathPhasePayload payload, IPayloadContext context) {
    context.enqueueWork(
        () -> {
          if (context.player().level().getEntity(payload.playerId()) instanceof Player player) {
            EntropyFoodService.installClientBreathView(player, payload.ticks(), payload.entropy());
          }
        });
  }
}
