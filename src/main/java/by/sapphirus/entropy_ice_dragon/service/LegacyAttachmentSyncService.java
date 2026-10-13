package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.compat.NeoForgeAttachmentCompat;
import by.sapphirus.entropy_ice_dragon.network.PlayerAttachmentSyncPayload;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Supplies the attachment packets missing from early NeoForge 21.1 versions. */
public final class LegacyAttachmentSyncService {
  private static final Map<UUID, PlayerAttachmentSyncPayload> LAST_SENT = new HashMap<>();

  private LegacyAttachmentSyncService() {}

  public static void syncIfChanged(ServerPlayer player) {
    if (NeoForgeAttachmentCompat.hasNativeSync()) {
      return;
    }

    PlayerAttachmentSyncPayload payload = PlayerAttachmentSyncPayload.from(player);
    PlayerAttachmentSyncPayload previous = LAST_SENT.put(player.getUUID(), payload);
    if (!payload.equals(previous)) {
      PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
    }
  }

  public static void forceSync(ServerPlayer player) {
    if (NeoForgeAttachmentCompat.hasNativeSync()) {
      return;
    }

    PlayerAttachmentSyncPayload payload = PlayerAttachmentSyncPayload.from(player);
    LAST_SENT.put(player.getUUID(), payload);
    PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
  }

  public static void syncTo(ServerPlayer source, ServerPlayer recipient) {
    if (!NeoForgeAttachmentCompat.hasNativeSync()) {
      PacketDistributor.sendToPlayer(recipient, PlayerAttachmentSyncPayload.from(source));
    }
  }

  public static void forget(ServerPlayer player) {
    if (!NeoForgeAttachmentCompat.hasNativeSync()) {
      LAST_SENT.remove(player.getUUID());
    }
  }
}
