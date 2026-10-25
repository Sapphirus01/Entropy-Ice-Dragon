package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.compat.EntropyCastingSupport;
import by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload;
import by.sapphirus.entropy_ice_dragon.network.EntropyDefenseVisualPayload.Kind;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Observer-only cast snapshots. Dragon Survival's casting flag is not sent to other players. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public final class EntropyDefenseCastVisualService {
  private static final ResourceLocation AVATAR =
      Entropy_ice_dragon.dragonSurvivalId("entropy_ice_avatar");
  private static final ResourceLocation TIMELINE =
      Entropy_ice_dragon.dragonSurvivalId("entropy_ice_timeline");
  private static final Map<UUID, TrackedCast> CASTS = new HashMap<>();

  private EntropyDefenseCastVisualService() {}

  public static long epoch(ServerPlayer player, boolean avatar) {
    TrackedCast cast = CASTS.get(player.getUUID());
    return cast != null
            && cast.avatar == avatar
            && cast.dimension.equals(player.level().dimension().location())
        ? cast.epoch
        : -1;
  }

  @SubscribeEvent
  public static void tick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) {
      return;
    }
    UUID id = player.getUUID();
    TrackedCast previous = CASTS.get(id);
    DragonAbilityInstance ability = MagicData.getData(player).getCurrentlyCasting();
    boolean eligible =
        player.isAlive()
            && !player.isSpectator()
            && PlayerUtil.playerIsEntropyIceDragon(player)
            && ability != null
            && (AVATAR.equals(ability.location()) || TIMELINE.equals(ability.location()))
            && ability.getCurrentTick() >= 0
            && ability.getCurrentTick() < 60;
    ResourceLocation dimension = player.level().dimension().location();
    if (!eligible) {
      if (previous != null) {
        CASTS.remove(id);
        if (previous.dimension.equals(dimension) && player.isAlive()) {
          EntropyDefenseVisualPayload.charge(
              player,
              previous.avatar ? Kind.AVATAR_CANCEL : Kind.TIMELINE_CANCEL,
              previous.epoch,
              0,
              0);
        }
      }
      return;
    }

    int rawTick = ability.getCurrentTick();
    long now = player.level().getGameTime();
    boolean changed =
        previous == null
            || previous.ability != ability
            || rawTick < previous.tick
            || !previous.dimension.equals(dimension);
    if (changed) {
      if (previous != null && previous.dimension.equals(dimension)) {
        EntropyDefenseVisualPayload.charge(
            player,
            previous.avatar ? Kind.AVATAR_CANCEL : Kind.TIMELINE_CANCEL,
            previous.epoch,
            0,
            0);
      }
      previous = new TrackedCast(ability, AVATAR.equals(ability.location()), dimension, now);
      CASTS.put(id, previous);
    }
    previous.tick = rawTick;
    if (changed || now - previous.sent >= 5) {
      var state = EntropyCastingSupport.state(ability);
      int duration = Math.clamp(state.entropyIceDragon$displayCastTime(60), 1, 60);
      int elapsed = Math.clamp(state.entropyIceDragon$displayCurrentTick(rawTick), 0, duration);
      EntropyDefenseVisualPayload.charge(
          player,
          previous.avatar ? Kind.AVATAR_CHARGE : Kind.TIMELINE_CHARGE,
          previous.epoch,
          elapsed,
          duration);
      previous.sent = now;
    }
  }

  @SubscribeEvent
  public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
    CASTS.remove(event.getEntity().getUUID());
  }

  @SubscribeEvent
  public static void stopped(ServerStoppedEvent event) {
    CASTS.clear();
  }

  private static final class TrackedCast {
    final DragonAbilityInstance ability;
    final boolean avatar;
    final ResourceLocation dimension;
    final long epoch;
    int tick;
    long sent;

    TrackedCast(
        DragonAbilityInstance ability, boolean avatar, ResourceLocation dimension, long epoch) {
      this.ability = ability;
      this.avatar = avatar;
      this.dimension = dimension;
      this.epoch = epoch;
    }
  }
}
