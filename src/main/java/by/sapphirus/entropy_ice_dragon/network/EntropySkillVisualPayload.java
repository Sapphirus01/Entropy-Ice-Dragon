package by.sapphirus.entropy_ice_dragon.network;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ephemeral server-confirmed presentation; never requests a gameplay action from the client. */
public record EntropySkillVisualPayload(
    int playerId,
    UUID playerUuid,
    ResourceLocation dimension,
    long tick,
    Kind kind,
    boolean high,
    int count,
    boolean dropped,
    Vec3 direction)
    implements CustomPacketPayload {
  public static final Type<EntropySkillVisualPayload> TYPE =
      new Type<>(Entropy_ice_dragon.addonId("entropy_skill_visual"));
  public static final StreamCodec<FriendlyByteBuf, EntropySkillVisualPayload> STREAM_CODEC =
      StreamCodec.ofMember(EntropySkillVisualPayload::write, EntropySkillVisualPayload::new);

  public enum Kind {
    CONDENSATION_COMPLETE,
    // Retired avatar values retain their wire ordinals for the remaining visual packets.
    AVATAR_HIT,
    CHAOS_BREATH_PULSE,
    AVATAR_SETTLE
  }

  private EntropySkillVisualPayload(FriendlyByteBuf buffer) {
    this(
        buffer.readVarInt(),
        buffer.readUUID(),
        buffer.readResourceLocation(),
        buffer.readLong(),
        buffer.readEnum(Kind.class),
        buffer.readBoolean(),
        buffer.readVarInt(),
        buffer.readBoolean(),
        new Vec3(buffer.readFloat(), buffer.readFloat(), buffer.readFloat()));
  }

  private void write(FriendlyByteBuf buffer) {
    buffer.writeVarInt(playerId);
    buffer.writeUUID(playerUuid);
    buffer.writeResourceLocation(dimension);
    buffer.writeLong(tick);
    buffer.writeEnum(kind);
    buffer.writeBoolean(high);
    buffer.writeVarInt(count);
    buffer.writeBoolean(dropped);
    buffer.writeFloat((float) direction.x);
    buffer.writeFloat((float) direction.y);
    buffer.writeFloat((float) direction.z);
  }

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  public static void send(ServerPlayer player, Kind kind, boolean high, int count, Vec3 direction) {
    send(player, kind, high, count, false, direction);
  }

  public static void send(
      ServerPlayer player, Kind kind, boolean high, int count, boolean dropped, Vec3 direction) {
    PacketDistributor.sendToPlayersTrackingEntityAndSelf(
        player,
        new EntropySkillVisualPayload(
            player.getId(),
            player.getUUID(),
            player.level().dimension().location(),
            player.level().getGameTime(),
            kind,
            high,
            Math.clamp(count, 0, 8),
            dropped,
            direction.lengthSqr() > 1.0E-8 ? direction.normalize() : Vec3.ZERO));
  }

  public static void handle(EntropySkillVisualPayload payload, IPayloadContext context) {
    context.enqueueWork(
        () -> {
          var level = context.player().level();
          if (!level.isClientSide
              || !level.dimension().location().equals(payload.dimension())
              || Math.abs(level.getGameTime() - payload.tick()) > 40
              || !Double.isFinite(payload.direction().lengthSqr())) {
            return;
          }
          if (level.getEntity(payload.playerId()) instanceof Player player
              && player.getUUID().equals(payload.playerUuid())
              && player.isAlive()
              && !player.isRemoved()) {
            ClientHandler.accept(player, payload);
          }
        });
  }

  /** Resolved only when handling a clientbound message on the logical client. */
  private static final class ClientHandler {
    private static void accept(Player player, EntropySkillVisualPayload payload) {
      switch (payload.kind()) {
        case CONDENSATION_COMPLETE ->
            by.sapphirus.entropy_ice_dragon.entity.client.EntropyCondensationRenderer.onCompleted(
                player, payload.high(), Math.clamp(payload.count(), 1, 8), payload.dropped());
        case CHAOS_BREATH_PULSE ->
            by.sapphirus.entropy_ice_dragon.entity.client.EntropyBreathModelRenderer.onChaosPulse(
                player);
        case AVATAR_HIT, AVATAR_SETTLE -> {}
      }
    }
  }
}
