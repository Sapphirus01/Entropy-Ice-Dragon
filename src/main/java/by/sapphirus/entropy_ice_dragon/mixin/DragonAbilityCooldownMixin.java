package by.sapphirus.entropy_ice_dragon.mixin;

import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceAvatarService;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adjusts Dragon Survival 2.0.51's two successful active-ability cooldown write paths. */
@Mixin(value = DragonAbilityInstance.class, remap = false)
public abstract class DragonAbilityCooldownMixin {
  @Unique private static final int ENTROPY_ICE_DRAGON$UNCHANGED = 0;
  @Unique private static final int ENTROPY_ICE_DRAGON$HALVED = 1;

  @Unique private int entropyIceDragon$releasedCooldownMode;
  @Unique private int entropyIceDragon$simpleCooldownMode;

  @Inject(
      method = "tickActions(Lnet/minecraft/world/entity/player/Player;)V",
      at = @At("HEAD"),
      require = 1,
      remap = false)
  private void entropyIceDragon$resetSimpleCooldownCapture(
      Player player, CallbackInfo callbackInfo) {
    this.entropyIceDragon$simpleCooldownMode = ENTROPY_ICE_DRAGON$UNCHANGED;
  }

  @ModifyExpressionValue(
      method = "tickActions(Lnet/minecraft/world/entity/player/Player;)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lby/dragonsurvivalteam/dragonsurvival/registry/dragon/ability/activation/Activation;getCooldown(I)I"),
      require = 1,
      remap = false)
  private int entropyIceDragon$modifySimpleCooldown(int originalCooldown, Player player) {
    DragonAbilityInstance instance = (DragonAbilityInstance) (Object) this;
    this.entropyIceDragon$simpleCooldownMode = entropyIceDragon$cooldownMode(player, instance);
    return entropyIceDragon$modifiedCooldown(
        originalCooldown, this.entropyIceDragon$simpleCooldownMode);
  }

  @Inject(
      method = "tickActions(Lnet/minecraft/world/entity/player/Player;)V",
      at = @At("TAIL"),
      require = 1,
      remap = false)
  private void entropyIceDragon$syncSimpleCooldown(Player player, CallbackInfo callbackInfo) {
    try {
      if (this.entropyIceDragon$simpleCooldownMode != ENTROPY_ICE_DRAGON$UNCHANGED
          && player instanceof ServerPlayer serverPlayer) {
        EntropyIceAvatarService.syncCooldown(serverPlayer, (DragonAbilityInstance) (Object) this);
      }
    } finally {
      this.entropyIceDragon$simpleCooldownMode = ENTROPY_ICE_DRAGON$UNCHANGED;
    }
  }

  @Inject(
      method = "release(Lnet/minecraft/world/entity/player/Player;)V",
      at = @At("HEAD"),
      require = 1,
      remap = false)
  private void entropyIceDragon$captureSuccessfulRelease(Player player, CallbackInfo callbackInfo) {
    DragonAbilityInstance instance = (DragonAbilityInstance) (Object) this;
    this.entropyIceDragon$releasedCooldownMode = entropyIceDragon$cooldownMode(player, instance);
  }

  @ModifyExpressionValue(
      method = "release(Lnet/minecraft/world/entity/player/Player;)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lby/dragonsurvivalteam/dragonsurvival/registry/dragon/ability/activation/Activation;getCooldown(I)I"),
      require = 1,
      remap = false)
  private int entropyIceDragon$modifyReleasedCooldown(int originalCooldown) {
    return entropyIceDragon$modifiedCooldown(
        originalCooldown, this.entropyIceDragon$releasedCooldownMode);
  }

  @Inject(
      method = "release(Lnet/minecraft/world/entity/player/Player;)V",
      at = @At("TAIL"),
      require = 1,
      remap = false)
  private void entropyIceDragon$syncAuthoritativeCooldown(
      Player player, CallbackInfo callbackInfo) {
    try {
      if (this.entropyIceDragon$releasedCooldownMode != ENTROPY_ICE_DRAGON$UNCHANGED
          && player instanceof ServerPlayer serverPlayer) {
        EntropyIceAvatarService.syncCooldown(serverPlayer, (DragonAbilityInstance) (Object) this);
      }
    } finally {
      this.entropyIceDragon$releasedCooldownMode = ENTROPY_ICE_DRAGON$UNCHANGED;
    }
  }

  @Unique
  private static int entropyIceDragon$cooldownMode(Player player, DragonAbilityInstance instance) {
    if (!(player instanceof ServerPlayer serverPlayer)
        || instance.isPassive()
        || !instance.isApplyingEffects()
        || !EntropyIceAvatarService.isCooldownReductionActive(serverPlayer)
        || EntropyIceAvatarService.ABILITY_ID.equals(instance.location())) {
      return ENTROPY_ICE_DRAGON$UNCHANGED;
    }
    return ENTROPY_ICE_DRAGON$HALVED;
  }

  @Unique
  private static int entropyIceDragon$modifiedCooldown(int originalCooldown, int mode) {
    return switch (mode) {
      case ENTROPY_ICE_DRAGON$HALVED -> EntropyIceAvatarService.halveCooldown(originalCooldown);
      default -> originalCooldown;
    };
  }
}
