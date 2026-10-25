package by.sapphirus.entropy_ice_dragon.network;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyDefenseCastVisualService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Event-only presentation. No client packet can request protection, damage or a teleport. */
@Slf4j
public record EntropyDefenseVisualPayload(
    int playerId,
    UUID playerUuid,
    ResourceLocation dimension,
    long tick,
    Kind kind,
    boolean high,
    Vec3 direction,
    float amount,
    int selected,
    List<Branch> branches,
    long castEpoch,
    int castElapsed,
    int castDuration)
    implements CustomPacketPayload {
  public static final Type<EntropyDefenseVisualPayload> TYPE =
      new Type<>(Entropy_ice_dragon.addonId("entropy_defense_visual"));
  public static final StreamCodec<FriendlyByteBuf, EntropyDefenseVisualPayload> STREAM_CODEC =
      StreamCodec.ofMember(EntropyDefenseVisualPayload::write, EntropyDefenseVisualPayload::new);

  public enum Kind {
    AVATAR_START,
    AVATAR_HIT,
    AVATAR_STACK,
    AVATAR_END,
    TIMELINE_START,
    TIMELINE_CONSUME,
    TIMELINE_END,
    TIMELINE_REPLACE,
    TIMELINE_ESCAPE,
    AVATAR_CHARGE,
    AVATAR_CANCEL,
    TIMELINE_CHARGE,
    TIMELINE_CANCEL
  }

  /** Position is the former server projection origin, before its -0.6 visual offset. */
  public record Branch(int index, Vec3 position, float yaw) {}

  public EntropyDefenseVisualPayload {
    branches = List.copyOf(branches);
  }

  private EntropyDefenseVisualPayload(FriendlyByteBuf b) {
    this(
        b.readVarInt(),
        b.readUUID(),
        b.readResourceLocation(),
        b.readLong(),
        b.readEnum(Kind.class),
        b.readBoolean(),
        new Vec3(b.readFloat(), b.readFloat(), b.readFloat()),
        b.readFloat(),
        b.readVarInt(),
        readBranches(b),
        b.readLong(),
        b.readVarInt(),
        b.readVarInt());
  }

  private static List<Branch> readBranches(FriendlyByteBuf b) {
    int count = b.readVarInt();
    if (count < 0 || count > 64) {
      throw new IllegalArgumentException("Invalid timeline visual count");
    }
    List<Branch> result = new ArrayList<>(count);
    for (int i = 0; i < count; i++) {
      result.add(
          new Branch(
              b.readVarInt(),
              new Vec3(b.readDouble(), b.readDouble(), b.readDouble()),
              b.readFloat()));
    }
    return result;
  }

  private void write(FriendlyByteBuf b) {
    b.writeVarInt(playerId);
    b.writeUUID(playerUuid);
    b.writeResourceLocation(dimension);
    b.writeLong(tick);
    b.writeEnum(kind);
    b.writeBoolean(high);
    b.writeFloat((float) direction.x);
    b.writeFloat((float) direction.y);
    b.writeFloat((float) direction.z);
    b.writeFloat(amount);
    b.writeVarInt(selected);
    b.writeVarInt(branches.size());
    for (Branch branch : branches) {
      b.writeVarInt(branch.index());
      b.writeDouble(branch.position().x);
      b.writeDouble(branch.position().y);
      b.writeDouble(branch.position().z);
      b.writeFloat(branch.yaw());
    }
    b.writeLong(castEpoch);
    b.writeVarInt(castElapsed);
    b.writeVarInt(castDuration);
  }

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  public static void avatar(
      ServerPlayer player, Kind kind, boolean high, Vec3 direction, float amount) {
    send(player, kind, high, direction, amount, -1, List.of());
  }

  public static void timeline(
      ServerPlayer player, Kind kind, boolean high, int selected, List<Branch> branches) {
    send(player, kind, high, Vec3.ZERO, 0, selected, branches);
  }

  public static void charge(ServerPlayer player, Kind kind, long epoch, int elapsed, int duration) {
    publish(
        player,
        new EntropyDefenseVisualPayload(
            player.getId(),
            player.getUUID(),
            player.level().dimension().location(),
            player.level().getGameTime(),
            kind,
            false,
            Vec3.ZERO,
            0,
            -1,
            List.of(),
            epoch,
            elapsed,
            duration));
  }

  private static void send(
      ServerPlayer player,
      Kind kind,
      boolean high,
      Vec3 direction,
      float amount,
      int selected,
      List<Branch> branches) {
    if (!finite(direction) || !Float.isFinite(amount) || branches.size() > 64) {
      return;
    }
    long epoch =
        kind == Kind.AVATAR_START || kind == Kind.TIMELINE_START
            ? EntropyDefenseCastVisualService.epoch(player, kind == Kind.AVATAR_START)
            : -1;
    publish(
        player,
        new EntropyDefenseVisualPayload(
            player.getId(),
            player.getUUID(),
            player.level().dimension().location(),
            player.level().getGameTime(),
            kind,
            high,
            direction.lengthSqr() > 1.0E-8 ? direction.normalize() : Vec3.ZERO,
            Math.clamp(amount, 0, 1_000_000),
            selected,
            branches,
            epoch,
            0,
            0));
  }

  private static void publish(ServerPlayer player, EntropyDefenseVisualPayload payload) {
    // Visual delivery must never roll back a completed skill or interrupt damage absorption.
    try {
      PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
    } catch (RuntimeException exception) {
      log.warn(
          "Could not publish {} presentation for {}", payload.kind(), player.getUUID(), exception);
    }
  }

  private static boolean finite(Vec3 point) {
    return Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
  }

  public static void handle(EntropyDefenseVisualPayload payload, IPayloadContext context) {
    context.enqueueWork(
        () -> {
          var level = context.player().level();
          if (!level.isClientSide
              || !level.dimension().location().equals(payload.dimension())
              || Math.abs(level.getGameTime() - payload.tick()) > 40
              || !finite(payload.direction())
              || !Float.isFinite(payload.amount())
              || payload.castDuration() < 0
              || payload.castDuration() > 60
              || payload.castElapsed() < 0
              || payload.castElapsed() > payload.castDuration()
              || ((payload.kind() == Kind.AVATAR_CHARGE || payload.kind() == Kind.TIMELINE_CHARGE)
                  && payload.castDuration() == 0)) {
            return;
          }
          for (Branch branch : payload.branches()) {
            if (branch.index() < 0
                || branch.index() >= 64
                || !finite(branch.position())
                || Math.abs(branch.position().x) > 60_000_000
                || Math.abs(branch.position().z) > 60_000_000
                || !Float.isFinite(branch.yaw())) {
              return;
            }
          }
          if (level.getEntity(payload.playerId()) instanceof Player player
              && player.getUUID().equals(payload.playerUuid())
              && player.isAlive()
              && !player.isRemoved()) {
            ClientHandler.accept(player, payload);
          }
        });
  }

  private static final class ClientHandler {
    private static void accept(Player player, EntropyDefenseVisualPayload payload) {
      switch (payload.kind()) {
        case AVATAR_START, AVATAR_HIT, AVATAR_STACK, AVATAR_END, AVATAR_CHARGE, AVATAR_CANCEL ->
            by.sapphirus.entropy_ice_dragon.entity.client.EntropyAvatarCrystalRenderer.accept(
                player, payload);
        default ->
            by.sapphirus.entropy_ice_dragon.entity.client.EntropyTimelineCrystalRenderer.accept(
                player, payload);
      }
    }
  }
}
