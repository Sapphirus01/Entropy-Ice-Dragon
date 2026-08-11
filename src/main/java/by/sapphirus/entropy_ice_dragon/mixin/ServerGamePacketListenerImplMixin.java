package by.sapphirus.entropy_ice_dragon.mixin;

import by.sapphirus.entropy_ice_dragon.service.ExileService;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rejects drop packets while allowing normal player-inventory use and hand swaps. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
  @Shadow public ServerPlayer player;

  @Inject(
      method =
          "handlePlayerAction(Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket;)V",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/server/level/ServerPlayer;resetLastActionTime()V",
              shift = At.Shift.AFTER),
      cancellable = true,
      require = 1)
  private void entropyIceDragon$blockDropAction(
      ServerboundPlayerActionPacket packet, CallbackInfo callbackInfo) {
    if (!ExileService.isExiled(this.player)) {
      return;
    }

    ServerboundPlayerActionPacket.Action action = packet.getAction();
    if (action == ServerboundPlayerActionPacket.Action.DROP_ITEM
        || action == ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS) {
      this.player.containerMenu.sendAllDataToRemote();
      callbackInfo.cancel();
    }
  }
}
