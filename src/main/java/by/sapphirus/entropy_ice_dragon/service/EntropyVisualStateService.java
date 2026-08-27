package by.sapphirus.entropy_ice_dragon.service;

import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbility;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;

/** Publishes only the compact server state required by public client-side visuals. */
public final class EntropyVisualStateService {
  private static final ResourceKey<DragonAbility> MAGIC_ABILITY = abilityKey("entropy_ice_magic");
  private static final ResourceKey<DragonAbility> CORE_ABILITY = abilityKey("entropy_ice_core");
  private static final ResourceKey<DragonAbility> ORDER_ABILITY = abilityKey("entropy_to_order");
  private static final ResourceKey<DragonAbility> CLAW_ABILITY =
      abilityKey("entropy_ice_claw_and_teeth");
  private static final ResourceKey<DragonAbility> WINGS_ABILITY = abilityKey("entropy_ice_wings");
  private static final ResourceKey<DragonAbility> SPIN_ABILITY = abilityKey("entropy_ice_spin");

  private static final int CHAOS_BREATH_ACTIVE_FLAG = 1 << 6;
  private static final int ORDER_LEVEL_SHIFT = 7;
  private static final int ORDER_LEVEL_MASK = 0b111 << ORDER_LEVEL_SHIFT;
  private static final int STACK_COUNT_SHIFT = 10;
  private static final int STACK_COUNT_MASK = 0b1_1111 << STACK_COUNT_SHIFT;
  private static final int CORE_LEVEL_SHIFT = 15;
  private static final int CORE_LEVEL_MASK = 0b111 << CORE_LEVEL_SHIFT;

  private EntropyVisualStateService() {}

  /** Reconciles change-driven attachments; unchanged values do not produce packets. */
  public static void reconcile(ServerPlayer player) {
    if (!PlayerUtil.playerIsEntropyIceDragon(player)) {
      removeIfPresent(player, EIDAttachments.ENTROPY_PASSIVE_VISUAL_STATE);
      removeIfPresent(player, EIDAttachments.ENTROPY_ICE_AREA_VISUAL_STATE);
      return;
    }

    updateIfChanged(
        player, EIDAttachments.ENTROPY_PASSIVE_VISUAL_STATE, createPassiveVisualState(player));
    updateIfChanged(
        player,
        EIDAttachments.ENTROPY_ICE_AREA_VISUAL_STATE,
        EntropyIceAreaService.createVisualState(player));
  }

  public static boolean hasAbilityVisual(Player player, PassiveAbilityVisual visual) {
    return (passiveVisualState(player) & visual.flag) != 0;
  }

  public static int orderAbilityLevel(Player player) {
    return (passiveVisualState(player) & ORDER_LEVEL_MASK) >>> ORDER_LEVEL_SHIFT;
  }

  public static int entropyIceStacks(Player player) {
    return (passiveVisualState(player) & STACK_COUNT_MASK) >>> STACK_COUNT_SHIFT;
  }

  public static boolean isChaosBreathActive(Player player) {
    return (passiveVisualState(player) & CHAOS_BREATH_ACTIVE_FLAG) != 0;
  }

  public static double coreThreshold(Player player) {
    Integer state = player.getExistingDataOrNull(EIDAttachments.ENTROPY_PASSIVE_VISUAL_STATE);
    int coreLevel =
        state == null
            ? DragonAbilityInstance.MIN_LEVEL
            : (state & CORE_LEVEL_MASK) >>> CORE_LEVEL_SHIFT;
    return Math.clamp(
        EntropyAttachmentHandler.BASE_CORE_THRESHOLD + coreLevel,
        EntropyAttachmentHandler.BASE_CORE_THRESHOLD,
        EntropyAttachmentHandler.MAX_CORE_THRESHOLD);
  }

  public static Integer areaVisualState(Player player) {
    return player.getExistingDataOrNull(EIDAttachments.ENTROPY_ICE_AREA_VISUAL_STATE);
  }

  private static int createPassiveVisualState(ServerPlayer player) {
    MagicData magic = MagicData.getData(player);
    int state = 0;
    state = addAbilityFlag(state, magic, MAGIC_ABILITY, PassiveAbilityVisual.MAGIC);
    state = addAbilityFlag(state, magic, CLAW_ABILITY, PassiveAbilityVisual.CLAW);
    state = addAbilityFlag(state, magic, WINGS_ABILITY, PassiveAbilityVisual.WINGS);
    state = addAbilityFlag(state, magic, SPIN_ABILITY, PassiveAbilityVisual.SPIN);

    DragonAbilityInstance coreAbility = magic.getAbility(CORE_ABILITY);
    int coreLevel =
        coreAbility == null
            ? DragonAbilityInstance.MIN_LEVEL
            : Math.clamp(
                coreAbility.level(),
                0,
                (int)
                    (EntropyAttachmentHandler.MAX_CORE_THRESHOLD
                        - EntropyAttachmentHandler.BASE_CORE_THRESHOLD));
    if (coreAbility != null) {
      state |= PassiveAbilityVisual.CORE.flag;
    }
    state |= coreLevel << CORE_LEVEL_SHIFT;

    DragonAbilityInstance orderAbility = magic.getAbility(ORDER_ABILITY);
    if (orderAbility != null) {
      state |= PassiveAbilityVisual.ORDER.flag;
      state |= Math.clamp(orderAbility.level(), 0, 4) << ORDER_LEVEL_SHIFT;
    }
    state |= EntropyIceStackService.getStacks(player) << STACK_COUNT_SHIFT;
    if (player.hasEffect(EIDEffects.ENTROPY_TIME_EFFECT)) {
      state |= CHAOS_BREATH_ACTIVE_FLAG;
    }
    return state;
  }

  private static int addAbilityFlag(
      int state, MagicData magic, ResourceKey<DragonAbility> ability, PassiveAbilityVisual visual) {
    return magic.getAbility(ability) == null ? state : state | visual.flag;
  }

  private static int passiveVisualState(Player player) {
    Integer state = player.getExistingDataOrNull(EIDAttachments.ENTROPY_PASSIVE_VISUAL_STATE);
    return state == null ? 0 : state;
  }

  private static void updateIfChanged(
      ServerPlayer player, Supplier<AttachmentType<Integer>> attachment, int state) {
    Integer previous = player.getExistingDataOrNull(attachment);
    if (state == 0) {
      if (previous != null) {
        player.removeData(attachment);
      }
    } else if (previous == null || previous.intValue() != state) {
      player.setData(attachment, state);
    }
  }

  private static void removeIfPresent(
      ServerPlayer player, Supplier<AttachmentType<Integer>> attachment) {
    if (player.getExistingDataOrNull(attachment) != null) {
      player.removeData(attachment);
    }
  }

  private static ResourceKey<DragonAbility> abilityKey(String path) {
    return ResourceKey.create(DragonAbility.REGISTRY, Entropy_ice_dragon.dragonSurvivalId(path));
  }

  public enum PassiveAbilityVisual {
    MAGIC(1),
    CORE(1 << 1),
    ORDER(1 << 2),
    CLAW(1 << 3),
    WINGS(1 << 4),
    SPIN(1 << 5);

    private final int flag;

    PassiveAbilityVisual(int flag) {
      this.flag = flag;
    }
  }
}
