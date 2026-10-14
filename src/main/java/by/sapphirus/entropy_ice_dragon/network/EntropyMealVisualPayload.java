package by.sapphirus.entropy_ice_dragon.network;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService.FoodProfile;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server-confirmed meal presentation sent to the eater and players tracking them. */
public record EntropyMealVisualPayload(
    int playerId, UUID playerUuid, ResourceLocation dimension, MealTone tone)
    implements CustomPacketPayload {
  public static final Type<EntropyMealVisualPayload> TYPE =
      new Type<>(Entropy_ice_dragon.addonId("entropy_meal_visual"));
  public static final StreamCodec<FriendlyByteBuf, EntropyMealVisualPayload> STREAM_CODEC =
      StreamCodec.ofMember(EntropyMealVisualPayload::write, EntropyMealVisualPayload::new);

  private EntropyMealVisualPayload(FriendlyByteBuf buffer) {
    this(
        buffer.readVarInt(),
        buffer.readUUID(),
        buffer.readResourceLocation(),
        buffer.readEnum(MealTone.class));
  }

  private void write(FriendlyByteBuf buffer) {
    buffer.writeVarInt(playerId);
    buffer.writeUUID(playerUuid);
    buffer.writeResourceLocation(dimension);
    buffer.writeEnum(tone);
  }

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  public static void handle(EntropyMealVisualPayload payload, IPayloadContext context) {
    context.enqueueWork(
        () -> {
          var level = context.player().level();
          if (!level.isClientSide || !level.dimension().location().equals(payload.dimension())) {
            return;
          }
          if (level.getEntity(payload.playerId()) instanceof Player player
              && player.getUUID().equals(payload.playerUuid())) {
            ClientHandler.accept(player, payload.tone());
          }
        });
  }

  /** Explicit values prevent the payload from requesting arbitrary particles, colors or counts. */
  public enum MealTone {
    ORDER,
    CHAOS,
    PROTECTION,
    MANA;

    public static MealTone forFood(FoodProfile food) {
      double delta = food.immediateEntropy() + food.slowEntropy();
      if (delta < 0) {
        return ORDER;
      }
      if (delta > 0) {
        return CHAOS;
      }
      return food.protection() != EntropyFoodService.Protection.NONE ? PROTECTION : MANA;
    }
  }

  /** Loaded only after the client-only payload handler has checked its logical side. */
  private static final class ClientHandler {
    private static void accept(Player player, MealTone tone) {
      by.sapphirus.entropy_ice_dragon.client.event.EntropyBodyFeedbackEvent.onMealCompleted(
          player, tone);
    }
  }
}
