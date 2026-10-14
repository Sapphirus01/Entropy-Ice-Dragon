package by.sapphirus.entropy_ice_dragon.event;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.damagetype.EIDDamageTypes;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.effect.EntropyBalanceLawEffect;
import by.sapphirus.entropy_ice_dragon.service.EntropyCoreService;
import by.sapphirus.entropy_ice_dragon.service.EntropyExperienceMath;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class EntropyBalanceLawEvent {
  @SubscribeEvent(priority = EventPriority.NORMAL)
  public static void onDamage(LivingDamageEvent.Pre event) {
    if (event.getEntity().level().isClientSide
        || !(event.getEntity() instanceof Player player)
        || !EntropyBalanceLawEffect.isEligible(player)) {
      return;
    }
    var damageTypeKey = event.getSource().typeHolder().unwrapKey();
    if (EntropyCoreService.isApplyingDamage(player)
        || (damageTypeKey.isPresent()
            && damageTypeKey.get().equals(EIDDamageTypes.ENTROPY_ICE_AVATAR))
        || EIDDamageTypes.isCondensationChaosIcicle(event.getSource())) {
      return;
    }

    float currentDamage = event.getNewDamage();
    if (!(currentDamage > 0.0F) || !Float.isFinite(currentDamage)) {
      return;
    }

    double entropy = EntropyAttachmentHandler.getEntropy(player);
    if (!Double.isFinite(entropy)) {
      return;
    }
    float modifiedDamage =
        (float) (currentDamage * EntropyExperienceMath.damageTakenMultiplier(entropy));
    if (Float.isFinite(modifiedDamage)) {
      event.setNewDamage(modifiedDamage);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onAttack(LivingDamageEvent.Pre event) {
    if (event.getEntity().level().isClientSide
        || !(event.getSource().getEntity() instanceof Player player)
        || !EntropyBalanceLawEffect.isEligible(player)
        || !isDirectMainHandMelee(event.getSource(), player)) {
      return;
    }

    float currentDamage = event.getNewDamage();
    if (!(currentDamage > 0.0F) || !Float.isFinite(currentDamage)) {
      return;
    }
    float modifiedDamage =
        (float)
            (currentDamage
                * EntropyExperienceMath.mainHandDamageMultiplier(
                    EntropyAttachmentHandler.getEntropy(player)));
    if (Float.isFinite(modifiedDamage)) {
      event.setNewDamage(modifiedDamage);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onEffectRemoved(MobEffectEvent.Remove event) {
    if (!event.isCanceled()
        && !event.getEntity().level().isClientSide
        && event.getEffect().is(EIDEffects.ENTROPY_BALANCE_LAW_EFFECT.getKey())) {
      EntropyBalanceLawEffect.removeManaRegenerationModifier(event.getEntity());
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onEffectExpired(MobEffectEvent.Expired event) {
    MobEffectInstance effect = event.getEffectInstance();
    if (!event.isCanceled()
        && !event.getEntity().level().isClientSide
        && effect != null
        && effect.is(EIDEffects.ENTROPY_BALANCE_LAW_EFFECT)) {
      EntropyBalanceLawEffect.removeManaRegenerationModifier(event.getEntity());
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerClone(PlayerEvent.Clone event) {
    if (!event.getEntity().level().isClientSide) {
      EntropyBalanceLawEffect.removeManaRegenerationModifier(event.getOriginal());
      EntropyBalanceLawEffect.removeManaRegenerationModifier(event.getEntity());
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onPlayerDeath(LivingDeathEvent event) {
    if (!event.isCanceled() && !event.getEntity().level().isClientSide) {
      EntropyBalanceLawEffect.removeManaRegenerationModifier(event.getEntity());
    }
  }

  @SubscribeEvent
  public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
    if (!event.getEntity().level().isClientSide) {
      EntropyBalanceLawEffect.removeManaRegenerationModifier(event.getEntity());
    }
  }

  @SubscribeEvent
  public static void onPlayerPostTick(PlayerTickEvent.Post event) {
    Player player = event.getEntity();
    if (!player.level().isClientSide
        && (!player.isAlive()
            || player.isRemoved()
            || player.isSpectator()
            || !EntropyBalanceLawEffect.isEligible(player))) {
      EntropyBalanceLawEffect.removeManaRegenerationModifier(player);
    }
  }

  private static boolean isDirectMainHandMelee(DamageSource source, Player player) {
    var weapon = source.getWeaponItem();
    return source.is(DamageTypes.PLAYER_ATTACK)
        && source.isDirect()
        && source.getEntity() == player
        && source.getDirectEntity() == player
        && weapon != null
        && !weapon.isEmpty()
        && weapon == player.getMainHandItem();
  }
}
