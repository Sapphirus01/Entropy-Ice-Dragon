package by.sapphirus.entropy_ice_dragon.client.gui.hud;

import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;

/** Read-only charge preview for abilities with a fixed entropy transaction on completion. */
final class EntropyCastPreview {
  private EntropyCastPreview() {}

  static boolean isCasting(LocalPlayer player) {
    return MagicData.getData(player).getCurrentlyCasting() != null;
  }

  static double entropyDelta(LocalPlayer player) {
    DragonAbilityInstance casting = MagicData.getData(player).getCurrentlyCasting();
    if (casting == null) {
      return Double.NaN;
    }
    ResourceLocation ability = casting.location();
    // Values follow the server completion paths in EntropyIceAreaService,
    // EntropyIceTimelineService, EntropyIceStormService, EntropyIceCondensationService,
    // EntropyRiftLeapService, and the order-missile entropy.mcfunction.
    if (is(ability, "entropy_ice_area")) return 5.0;
    if (is(ability, "entropy_ice_timeline")) return 4.0;
    if (is(ability, "entropy_ice_storm")) return 10.0;
    if (is(ability, "entropy_order_missile")) return 2.0;
    if (is(ability, "entropy_rift_leap")) return -1.0;
    if (is(ability, "entropy_ice_condensation") && EntropyIceStackService.getStacks(player) >= 3)
      return -0.5;
    return Double.NaN;
  }

  private static boolean is(ResourceLocation ability, String path) {
    return Entropy_ice_dragon.dragonSurvivalId(path).equals(ability);
  }
}
