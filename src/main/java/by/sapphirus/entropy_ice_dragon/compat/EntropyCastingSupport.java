package by.sapphirus.entropy_ice_dragon.compat;

import by.dragonsurvivalteam.dragonsurvival.registry.DSEffects;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Limits food and transition casting bonuses to the four supported major abilities. */
public final class EntropyCastingSupport {
  private static final Set<ResourceLocation> MAJOR_ABILITIES =
      Set.of(
          Entropy_ice_dragon.dragonSurvivalId("entropy_ice_area"),
          Entropy_ice_dragon.dragonSurvivalId("entropy_ice_avatar"),
          Entropy_ice_dragon.dragonSurvivalId("entropy_ice_timeline"),
          Entropy_ice_dragon.dragonSurvivalId("entropy_ice_storm"));

  private EntropyCastingSupport() {}

  public static boolean isEligible(Player player, DragonAbilityInstance instance) {
    return instance != null
        && MAJOR_ABILITIES.contains(instance.location())
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  public static boolean isFreeCast(Player player) {
    return player.hasInfiniteMaterials() || player.hasEffect(DSEffects.SOURCE_OF_MAGIC);
  }

  public static EntropyCastingState state(DragonAbilityInstance instance) {
    return (EntropyCastingState) (Object) instance;
  }
}
