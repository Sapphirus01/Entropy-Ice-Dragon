package by.sapphirus.entropy_ice_dragon.mixin;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateHandler;
import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropySpeciesCleanupService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Both DS 2.0.51 and 2.0.72 route species selection and human reversion through this setter. */
@Mixin(value = DragonStateHandler.class, remap = false)
public abstract class DragonSpeciesChangeMixin {
  @Unique
  private static final ResourceLocation ENTROPY_ICE_DRAGON$SPECIES =
      Entropy_ice_dragon.dragonSurvivalId("entropy_ice_dragon");

  @Inject(
      method =
          "setSpecies(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/Holder;Z)V",
      at = @At("HEAD"),
      require = 1,
      remap = false)
  private void entropyIceDragon$clearDepartingSpecies(
      Player player,
      Holder<DragonSpecies> species,
      boolean savedForSoul,
      CallbackInfo callbackInfo) {
    if (player instanceof ServerPlayer serverPlayer
        && (Object) this == DragonStateProvider.getData(player)
        && PlayerUtil.playerIsEntropyIceDragon(player)
        && (species == null || !species.is(ENTROPY_ICE_DRAGON$SPECIES))) {
      EntropySpeciesCleanupService.onSpeciesExit(serverPlayer);
    }
  }
}
