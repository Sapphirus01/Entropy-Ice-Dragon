package by.sapphirus.entropy_ice_dragon.mixin;

import by.dragonsurvivalteam.dragonsurvival.network.syncing.SyncMana;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.compat.EntropyCastingState;
import by.sapphirus.entropy_ice_dragon.compat.EntropyCastingSupport;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps Dragon Survival 2.0.51's original action and payment timeline intact. */
@Mixin(value = DragonAbilityInstance.class, remap = false)
public abstract class DragonAbilityCastingMixin implements EntropyCastingState {
  @Shadow private int currentTick;

  @Unique private boolean entropyIceDragon$prepared;
  @Unique private boolean entropyIceDragon$paid;
  @Unique private int entropyIceDragon$effectiveCastTime;
  @Unique private int entropyIceDragon$pendingOffset;
  @Unique private int entropyIceDragon$appliedOffset;
  @Unique private MobEffectInstance entropyIceDragon$pulse;
  @Unique private long entropyIceDragon$pulseExpiresAt;

  @Override
  public void entropyIceDragon$prepareCast(Player player, int originalCastTime) {
    this.entropyIceDragon$clearCast();
    DragonAbilityInstance instance = (DragonAbilityInstance) (Object) this;
    if (!EntropyCastingSupport.isEligible(player, instance)) {
      return;
    }

    this.entropyIceDragon$prepared = true;
    this.entropyIceDragon$effectiveCastTime = originalCastTime;
    MobEffectInstance pulse = player.getEffect(EIDEffects.CHAOS_PULSE_EFFECT);
    if (pulse == null || originalCastTime <= 1) {
      return;
    }

    this.entropyIceDragon$pulse = pulse;
    this.entropyIceDragon$pulseExpiresAt = entropyIceDragon$expiresAt(player, pulse);
    this.entropyIceDragon$effectiveCastTime =
        Math.max(1, (int) Math.ceil(originalCastTime * 0.65));
    this.entropyIceDragon$pendingOffset =
        originalCastTime - this.entropyIceDragon$effectiveCastTime;
  }

  @Override
  public int entropyIceDragon$displayCastTime(int originalCastTime) {
    return this.entropyIceDragon$prepared
        ? this.entropyIceDragon$effectiveCastTime
        : originalCastTime;
  }

  @Override
  public int entropyIceDragon$displayCurrentTick(int originalCurrentTick) {
    return this.entropyIceDragon$prepared
        ? Math.max(0, originalCurrentTick - this.entropyIceDragon$appliedOffset)
        : originalCurrentTick;
  }

  @Inject(
      method = "tickActions(Lnet/minecraft/world/entity/player/Player;)V",
      at = @At("HEAD"),
      require = 1,
      remap = false)
  private void entropyIceDragon$advanceCharge(Player player, CallbackInfo callbackInfo) {
    if (this.entropyIceDragon$pendingOffset <= 0) {
      return;
    }
    // Preserve DS's currentTick == 1 charging sound and animation before skipping charge ticks.
    if (this.entropyIceDragon$effectiveCastTime == 1 || this.currentTick >= 1) {
      this.currentTick += this.entropyIceDragon$pendingOffset;
      this.entropyIceDragon$appliedOffset = this.entropyIceDragon$pendingOffset;
      this.entropyIceDragon$pendingOffset = 0;
    }
  }

  @ModifyExpressionValue(
      method = "hasEnoughMana(Lnet/minecraft/world/entity/player/Player;)Z",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lby/dragonsurvivalteam/dragonsurvival/registry/dragon/ability/activation/Activation;getInitialManaCost(I)F"),
      require = 1,
      remap = false)
  private float entropyIceDragon$previewInitialCost(float originalCost, Player player) {
    if (!EntropyCastingSupport.isEligible(player, (DragonAbilityInstance) (Object) this)
        || EntropyCastingSupport.isFreeCast(player)) {
      return originalCost;
    }
    return EntropyFoodService.previewInitialCost(player, originalCost);
  }

  @WrapOperation(
      method = "tickActions(Lnet/minecraft/world/entity/player/Player;)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lby/dragonsurvivalteam/dragonsurvival/common/handlers/magic/ManaHandler;consumeMana(Lnet/minecraft/world/entity/player/Player;F)V",
              ordinal = 0),
      require = 1,
      remap = false)
  private void entropyIceDragon$payInitialCost(
      Player player, float cost, Operation<Void> original) {
    if (!EntropyCastingSupport.isEligible(player, (DragonAbilityInstance) (Object) this)
        || EntropyCastingSupport.isFreeCast(player)
        || cost <= 0.0F) {
      original.call(player, cost);
      return;
    }

    if (this.entropyIceDragon$paid) {
      return;
    }
    this.entropyIceDragon$paid = true;
    if (!(player instanceof ServerPlayer serverPlayer)) {
      // The authoritative SyncMana may arrive before this client's final charging tick.
      // Do not subtract again from that mirror; the server publishes the completed payment.
      return;
    }
    float remainingCost = EntropyFoodService.consumeStoredMana(player, cost);
    original.call(player, remainingCost);
    MobEffectInstance currentPulse = player.getEffect(EIDEffects.CHAOS_PULSE_EFFECT);
    if (this.entropyIceDragon$appliedOffset > 0
        && currentPulse != null
        && currentPulse == this.entropyIceDragon$pulse
        && entropyIceDragon$expiresAt(player, currentPulse)
            <= this.entropyIceDragon$pulseExpiresAt + 1) {
      // A pulse refreshed during this cast belongs to the next cast.
      player.removeEffect(EIDEffects.CHAOS_PULSE_EFFECT);
    }
    PacketDistributor.sendToPlayer(
        serverPlayer, new SyncMana(MagicData.getData(player).getCurrentMana()));
  }

  @Inject(
      method = "setActive(Lnet/minecraft/world/entity/player/Player;Z)V",
      at = @At("TAIL"),
      require = 1,
      remap = false)
  private void entropyIceDragon$clearStoppedCast(
      Player player, boolean active, CallbackInfo callbackInfo) {
    if (!active) {
      this.entropyIceDragon$clearCast();
    }
  }

  @Inject(
      method = "release(Lnet/minecraft/world/entity/player/Player;)V",
      at = @At("TAIL"),
      require = 1,
      remap = false)
  private void entropyIceDragon$clearReleasedCast(Player player, CallbackInfo callbackInfo) {
    this.entropyIceDragon$clearCast();
  }

  @Unique
  private static long entropyIceDragon$expiresAt(Player player, MobEffectInstance effect) {
    return player.level().getGameTime() + Math.max(0, effect.getDuration());
  }

  @Unique
  private void entropyIceDragon$clearCast() {
    this.entropyIceDragon$prepared = false;
    this.entropyIceDragon$paid = false;
    this.entropyIceDragon$effectiveCastTime = 0;
    this.entropyIceDragon$pendingOffset = 0;
    this.entropyIceDragon$appliedOffset = 0;
    this.entropyIceDragon$pulse = null;
    this.entropyIceDragon$pulseExpiresAt = 0;
  }
}
