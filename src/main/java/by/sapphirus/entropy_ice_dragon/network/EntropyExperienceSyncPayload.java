package by.sapphirus.entropy_ice_dragon.network;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyExperienceView;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Sent only to the player whose HUD consumes the snapshot. */
public record EntropyExperienceSyncPayload(int playerId, EntropyExperienceView view)
    implements CustomPacketPayload {
  public static final Type<EntropyExperienceSyncPayload> TYPE =
      new Type<>(Entropy_ice_dragon.addonId("entropy_experience_sync"));
  public static final StreamCodec<FriendlyByteBuf, EntropyExperienceSyncPayload> STREAM_CODEC =
      StreamCodec.ofMember(EntropyExperienceSyncPayload::write, EntropyExperienceSyncPayload::new);

  private EntropyExperienceSyncPayload(FriendlyByteBuf buffer) {
    this(
        buffer.readVarInt(),
        new EntropyExperienceView(
            buffer.readDouble(), buffer.readVarInt(), buffer.readVarInt(), buffer.readFloat()));
  }

  private void write(FriendlyByteBuf buffer) {
    buffer.writeVarInt(playerId);
    buffer.writeDouble(view.corePressure());
    buffer.writeVarInt(view.coreGraceTicks());
    buffer.writeVarInt(view.crystallizationTicks());
    buffer.writeFloat(view.avatarDamage());
  }

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  public static void handle(EntropyExperienceSyncPayload payload, IPayloadContext context) {
    context.enqueueWork(
        () -> {
          var player = context.player();
          if (player.getId() == payload.playerId()) {
            player.setData(EIDAttachments.ENTROPY_EXPERIENCE_VIEW, payload.view());
          }
        });
  }
}
