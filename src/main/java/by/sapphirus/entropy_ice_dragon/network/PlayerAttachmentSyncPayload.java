package by.sapphirus.entropy_ice_dragon.network;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Manual fallback for attachment synchronization on NeoForge versions without native support. */
public record PlayerAttachmentSyncPayload(
    int playerId,
    double entropy,
    boolean hasAvatarBand,
    boolean highEntropyAvatar,
    int passiveVisualState,
    int areaVisualState,
    boolean customRevival)
    implements CustomPacketPayload {
  public static final Type<PlayerAttachmentSyncPayload> TYPE =
      new Type<>(Entropy_ice_dragon.addonId("player_attachment_sync"));
  public static final StreamCodec<FriendlyByteBuf, PlayerAttachmentSyncPayload> STREAM_CODEC =
      StreamCodec.ofMember(PlayerAttachmentSyncPayload::write, PlayerAttachmentSyncPayload::new);

  private PlayerAttachmentSyncPayload(FriendlyByteBuf buffer) {
    this(
        buffer.readVarInt(),
        buffer.readDouble(),
        buffer.readBoolean(),
        buffer.readBoolean(),
        buffer.readVarInt(),
        buffer.readVarInt(),
        buffer.readBoolean());
  }

  public static PlayerAttachmentSyncPayload from(ServerPlayer player) {
    Boolean avatarBand =
        player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_AVATAR_HIGH_ENTROPY);
    Integer passiveState =
        player.getExistingDataOrNull(EIDAttachments.ENTROPY_PASSIVE_VISUAL_STATE);
    Integer areaState = player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_AREA_VISUAL_STATE);
    boolean customRevival =
        Boolean.TRUE.equals(
            player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL));
    return new PlayerAttachmentSyncPayload(
        player.getId(),
        EntropyAttachmentHandler.getEntropy(player),
        avatarBand != null,
        Boolean.TRUE.equals(avatarBand),
        passiveState == null ? 0 : passiveState,
        areaState == null ? 0 : areaState,
        customRevival);
  }

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  private void write(FriendlyByteBuf buffer) {
    buffer.writeVarInt(this.playerId);
    buffer.writeDouble(this.entropy);
    buffer.writeBoolean(this.hasAvatarBand);
    buffer.writeBoolean(this.highEntropyAvatar);
    buffer.writeVarInt(this.passiveVisualState);
    buffer.writeVarInt(this.areaVisualState);
    buffer.writeBoolean(this.customRevival);
  }

  public static void handle(PlayerAttachmentSyncPayload payload, IPayloadContext context) {
    context.enqueueWork(
        () -> {
          Player receiver = context.player();
          Entity entity = receiver.level().getEntity(payload.playerId());
          if (!(entity instanceof Player player)) {
            return;
          }

          player.setData(EIDAttachments.ENTROPY, EntropyAttachmentHandler.clamp(payload.entropy()));
          if (payload.hasAvatarBand()) {
            player.setData(
                EIDAttachments.ENTROPY_ICE_AVATAR_HIGH_ENTROPY, payload.highEntropyAvatar());
          } else {
            player.removeData(EIDAttachments.ENTROPY_ICE_AVATAR_HIGH_ENTROPY);
          }
          setOrRemove(
              player, EIDAttachments.ENTROPY_PASSIVE_VISUAL_STATE, payload.passiveVisualState());
          setOrRemove(
              player, EIDAttachments.ENTROPY_ICE_AREA_VISUAL_STATE, payload.areaVisualState());
          if (payload.customRevival()) {
            player.setData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL, true);
          } else {
            player.removeData(EIDAttachments.ENTROPY_ICE_REVIVAL_IS_CUSTOM_REVIVAL);
          }
        });
  }

  private static void setOrRemove(
      Player player, Supplier<AttachmentType<Integer>> attachment, int value) {
    if (value == 0) {
      player.removeData(attachment);
    } else {
      player.setData(attachment, value);
    }
  }
}
