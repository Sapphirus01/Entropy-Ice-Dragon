package by.sapphirus.entropy_ice_dragon.compat;

import net.minecraft.world.entity.player.Player;

/** Per-cast state supplied by the Dragon Survival ability-instance mixin. */
public interface EntropyCastingState {
  void entropyIceDragon$prepareCast(Player player, int originalCastTime);

  int entropyIceDragon$displayCastTime(int originalCastTime);

  int entropyIceDragon$displayCurrentTick(int originalCurrentTick);
}
