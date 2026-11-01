package by.sapphirus.entropy_ice_dragon.client.gui.hud;

import by.dragonsurvivalteam.dragonsurvival.common.codecs.MiscResources;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Selects artwork for the existing mana HUD without changing its mana or animation rules. */
public final class EntropyManaSprites {
  private static final MiscResources.ManaSprites LOW = sprites("low");
  private static final MiscResources.ManaSprites MEDIUM = sprites("medium");
  private static final MiscResources.ManaSprites HIGH = sprites("high");

  private EntropyManaSprites() {}

  public static Optional<MiscResources.ManaSprites> forPlayer(
      Player player, Optional<MiscResources.ManaSprites> original) {
    if (player == null || PlayerUtil.playerIsNotEntropyIceDragon(player)) {
      return original;
    }
    // These are the fixed visual phase bands also used by EntropyFoodHud.
    double entropy = EntropyAttachmentHandler.getEntropy(player);
    return Optional.of(entropy < 8.0 ? LOW : entropy < 14.0 ? MEDIUM : HIGH);
  }

  private static MiscResources.ManaSprites sprites(String phase) {
    return new MiscResources.ManaSprites(
        texture(phase, "full"),
        texture(phase, "reserved"),
        texture(phase, "recovery"),
        texture(phase, "empty"));
  }

  private static ResourceLocation texture(String phase, String state) {
    return Entropy_ice_dragon.addonId(
        "textures/gui/custom/mana_icons/entropy_phases/" + phase + "/" + state + ".png");
  }
}
