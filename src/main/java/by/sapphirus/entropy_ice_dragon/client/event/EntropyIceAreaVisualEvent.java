package by.sapphirus.entropy_ice_dragon.client.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAreaService;
import by.sapphirus.entropy_ice_dragon.service.EntropyVisualStateService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Generates synchronized area particles on every client tracking the caster. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyIceAreaVisualEvent {
  private EntropyIceAreaVisualEvent() {}

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    ClientLevel level = minecraft.level;
    Player observer = minecraft.player;
    if (level == null || observer == null || minecraft.isPaused()) {
      return;
    }

    for (Player caster : level.players()) {
      Integer visualState = EntropyVisualStateService.areaVisualState(caster);
      if (visualState != null
          && caster.isAlive()
          && !caster.isRemoved()
          && !caster.isInvisibleTo(observer)
          && !caster.hasEffect(EIDEffects.EXILE_EFFECT)) {
        EntropyIceAreaService.spawnSyncedClientParticles(caster, visualState);
      }
    }
  }
}
