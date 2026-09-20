package by.sapphirus.entropy_ice_dragon.event;

import by.dragonsurvivalteam.dragonsurvival.common.handlers.magic.ManaHandler;
import by.dragonsurvivalteam.dragonsurvival.network.syncing.SyncMana;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.utils.EventUtil;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.neoforged.neoforge.network.PacketDistributor;

@Slf4j
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID)
public class DietEvent {
  private static final Map<String, SpecialFoodEffect> SPECIAL_FOOD_EFFECTS =
      Map.ofEntries(
          Map.entry("minecraft:ice", entropy(-1)),
          Map.entry("minecraft:packed_ice", entropy(-2)),
          Map.entry("minecraft:blue_ice", entropy(-4)),
          Map.entry("minecraft:snow", entropy(-1)),
          Map.entry("minecraft:snow_block", entropy(-2)),
          Map.entry("entropy_ice_dragon:entropy_frost_berry", entropy(-1)),
          Map.entry("entropy_ice_dragon:entropy_ice_dragon_treat", entropy(-4)),
          Map.entry("entropy_ice_dragon:rift_pepper_skewer", entropy(2)),
          Map.entry("entropy_ice_dragon:chaos_crystal_candy", entropy(4)),
          Map.entry("entropy_ice_dragon:void_berry_pie", entropy(6)),
          Map.entry("entropy_ice_dragon:unstable_core_feast", entropy(9)),
          Map.entry("entropy_ice_dragon:ordered_snow_jelly", entropy(-2)),
          Map.entry("entropy_ice_dragon:crystalline_mint_cake", entropy(-4)),
          Map.entry("entropy_ice_dragon:timeline_sorbet", entropy(-6)),
          Map.entry("entropy_ice_dragon:absolute_zero_platter", entropy(-10)),
          Map.entry("entropy_ice_dragon:mana_frost_cookie", mana(3)),
          Map.entry("entropy_ice_dragon:arcane_ice_pudding", mana(7)),
          Map.entry("entropy_ice_dragon:condensed_mana_ice_crystal", mana(12)),
          Map.entry(
              "entropy_ice_dragon:core_stabilizer_tart",
              protection(Protection.CORE_STABILITY, 120 * 20)),
          Map.entry(
              "entropy_ice_dragon:thermal_seal_jelly",
              protection(Protection.THERMAL_SEAL, 180 * 20)));

  @SubscribeEvent
  public static void onItemUseFinish(Finish event) {
    if (EventUtil.entityEvenNotHasPlayer(event)) {
      return;
    }

    Player player = EventUtil.getPlayerFromEntityEvent(event);
    if (player.level().isClientSide || PlayerUtil.playerIsNotEntropyIceDragon(player)) {
      return;
    }

    String itemId = BuiltInRegistries.ITEM.getKey(event.getItem().getItem()).toString();
    if (itemId.isEmpty()) {
      return;
    }

    SpecialFoodEffect foodEffect = SPECIAL_FOOD_EFFECTS.get(itemId);
    if (foodEffect == null) {
      return;
    }

    if (foodEffect.entropyChange() != 0.0) {
      EntropyAttachmentHandler.addEntropy(player, foodEffect.entropyChange());
    }
    if (foodEffect.manaRestore() > 0.0F) {
      replenishMana(player, foodEffect.manaRestore());
    }
    applyProtection(player, foodEffect);
  }

  private static void replenishMana(Player player, float amount) {
    ManaHandler.replenishMana(player, amount);
    if (player instanceof ServerPlayer serverPlayer) {
      PacketDistributor.sendToPlayer(
          serverPlayer, new SyncMana(MagicData.getData(player).getCurrentMana()));
    }
  }

  private static void applyProtection(Player player, SpecialFoodEffect foodEffect) {
    if (foodEffect.protection() == Protection.CORE_STABILITY) {
      player.addEffect(
          new MobEffectInstance(EIDEffects.CORE_STABILITY_EFFECT, foodEffect.durationTicks()));
      player.removeEffect(MobEffects.WEAKNESS);
      player.removeEffect(MobEffects.DIG_SLOWDOWN);
      player.removeEffect(MobEffects.WITHER);
    } else if (foodEffect.protection() == Protection.THERMAL_SEAL) {
      player.addEffect(
          new MobEffectInstance(EIDEffects.THERMAL_SEAL_EFFECT, foodEffect.durationTicks()));
      player.addEffect(
          new MobEffectInstance(MobEffects.FIRE_RESISTANCE, foodEffect.durationTicks()));
    }
  }

  private static SpecialFoodEffect entropy(double change) {
    return new SpecialFoodEffect(change, 0.0F, Protection.NONE, 0);
  }

  private static SpecialFoodEffect mana(float amount) {
    return new SpecialFoodEffect(0.0, amount, Protection.NONE, 0);
  }

  private static SpecialFoodEffect protection(Protection protection, int durationTicks) {
    return new SpecialFoodEffect(0.0, 0.0F, protection, durationTicks);
  }

  private enum Protection {
    NONE,
    CORE_STABILITY,
    THERMAL_SEAL
  }

  private record SpecialFoodEffect(
      double entropyChange, float manaRestore, Protection protection, int durationTicks) {}
}
