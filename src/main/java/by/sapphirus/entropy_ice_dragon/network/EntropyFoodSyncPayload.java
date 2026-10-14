package by.sapphirus.entropy_ice_dragon.network;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Private food progress and prepaid mana, also used by the client's cast eligibility check. */
public record EntropyFoodSyncPayload(
    int playerId,
    double entropy,
    float mana,
    float storedMana,
    int breathTicks,
    double breathEntropy)
    implements CustomPacketPayload {
  public static final Type<EntropyFoodSyncPayload> TYPE =
      new Type<>(Entropy_ice_dragon.addonId("entropy_food_sync"));
  public static final StreamCodec<FriendlyByteBuf, EntropyFoodSyncPayload> STREAM_CODEC =
      StreamCodec.ofMember(EntropyFoodSyncPayload::write, EntropyFoodSyncPayload::new);

  public EntropyFoodSyncPayload {
    entropy = Double.isFinite(entropy) ? Math.clamp(entropy, -20.0, 20.0) : 0.0;
    mana = Float.isFinite(mana) ? Math.clamp(mana, 0.0F, 20.0F) : 0.0F;
    storedMana = Float.isFinite(storedMana) ? Math.clamp(storedMana, 0.0F, 12.0F) : 0.0F;
    breathTicks = Math.clamp(breathTicks, 0, 160);
    breathEntropy = Double.isFinite(breathEntropy) ? Math.clamp(breathEntropy, 0.0, 20.0) : 0.0;
  }

  private EntropyFoodSyncPayload(FriendlyByteBuf buffer) {
    this(
        buffer.readVarInt(),
        buffer.readDouble(),
        buffer.readFloat(),
        buffer.readFloat(),
        buffer.readVarInt(),
        buffer.readDouble());
  }

  private void write(FriendlyByteBuf buffer) {
    buffer.writeVarInt(playerId);
    buffer.writeDouble(entropy);
    buffer.writeFloat(mana);
    buffer.writeFloat(storedMana);
    buffer.writeVarInt(breathTicks);
    buffer.writeDouble(breathEntropy);
  }

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  public static void handle(EntropyFoodSyncPayload payload, IPayloadContext context) {
    context.enqueueWork(
        () -> {
          var player = context.player();
          if (player.getId() == payload.playerId()) {
            EntropyFoodService.installClientView(
                player,
                payload.entropy(),
                payload.mana(),
                payload.storedMana(),
                payload.breathTicks(),
                payload.breathEntropy());
          }
        });
  }
}
