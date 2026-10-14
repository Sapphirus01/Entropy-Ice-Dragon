package by.sapphirus.entropy_ice_dragon.client.event;

import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.slf4j.Logger;

/** A separate post chain bends the completed world image before any HUD is drawn. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyRiftCastVisualEvent {
  private static final Logger LOGGER = LogUtils.getLogger();
  private static final ResourceLocation ABILITY =
      Entropy_ice_dragon.dragonSurvivalId("entropy_rift_leap");
  private static final ResourceLocation POST =
      Entropy_ice_dragon.addonId("shaders/post/rift_cast.json");
  private static final int CAST_TICKS = 20;
  private static final int RELEASE_TICKS = 6;
  private static ClientLevel visualLevel;
  private static PostChain chain;
  private static RenderTarget chainTarget;
  private static int chainWidth;
  private static int chainHeight;
  private static boolean shaderUnavailable;
  private static boolean charging;
  private static float previousChargeProgress;
  private static float chargeProgress;
  private static float chargeStartStrength;
  private static float releaseStartStrength;
  private static int releaseTicks = RELEASE_TICKS;
  private static long visualTicks;

  private EntropyRiftCastVisualEvent() {}

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    if (visualLevel != minecraft.level) {
      closeChain();
      visualLevel = minecraft.level;
      resetMotion();
      shaderUnavailable = false;
    }
    if (minecraft.level == null
        || minecraft.player == null
        || !minecraft.player.isAlive()
        || minecraft.player.isSpectator()) {
      closeChain();
      resetMotion();
      return;
    }
    if (minecraft.isPaused()) {
      return;
    }
    visualTicks++;
    DragonAbilityInstance casting = MagicData.getData(minecraft.player).getCurrentlyCasting();
    if (casting != null && ABILITY.equals(casting.location())) {
      float progress = Math.clamp((casting.getCurrentTick() + 1.0F) / CAST_TICKS, 0.0F, 1.0F);
      if (!charging || progress < chargeProgress) {
        // A recast inherits the previous envelope's endpoint rather than snapping to zero.
        chargeStartStrength = sampleStrength(1.0F);
        previousChargeProgress = 0.0F;
      } else {
        previousChargeProgress = chargeProgress;
      }
      chargeProgress = progress;
      charging = true;
    } else if (charging) {
      releaseStartStrength = sampleStrength(1.0F);
      releaseTicks = 0;
      charging = false;
    } else {
      releaseTicks = Math.min(releaseTicks + 1, RELEASE_TICKS);
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void onRenderGui(RenderGuiEvent.Pre event) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.level == null
        || visualLevel != minecraft.level
        || minecraft.player == null
        || !minecraft.player.isAlive()
        || minecraft.player.isSpectator()
        || shaderUnavailable) {
      return;
    }
    float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
    float progress = Math.clamp(sampleStrength(partial), 0.0F, 1.0F);
    float amount = progress * minecraft.options.screenEffectScale().get().floatValue();
    if (amount < 0.001F) {
      return;
    }

    RenderTarget main = minecraft.getMainRenderTarget();
    if (main.width <= 0 || main.height <= 0) {
      return;
    }
    try {
      if (chain == null || chainTarget != main) {
        closeChain();
        chain =
            new PostChain(
                minecraft.getTextureManager(), minecraft.getResourceManager(), main, POST);
        chainTarget = main;
        chainWidth = main.width;
        chainHeight = main.height;
        chain.resize(chainWidth, chainHeight);
      } else if (chainWidth != main.width || chainHeight != main.height) {
        chainWidth = main.width;
        chainHeight = main.height;
        chain.resize(chainWidth, chainHeight);
      }
      chain.setUniform("Strength", amount);
      chain.setUniform("WarpProgress", progress);
      // Continuous, low-frequency scene sway. Squaring the envelope keeps early charge quiet.
      double time = (double) visualTicks + partial;
      float swayStrength = amount * amount;
      chain.setUniform(
          "SwayX",
          (float)
              (0.003
                  * swayStrength
                  * (0.72 * Math.sin(time * 0.18) + 0.28 * Math.sin(time * 0.31))));
      chain.setUniform(
          "SwayY",
          (float)
              (0.002
                  * swayStrength
                  * (0.70 * Math.sin(time * 0.13 + 0.8) + 0.30 * Math.sin(time * 0.23))));
      event.getGuiGraphics().flush();
      chain.process(0.0F);
    } catch (IOException | RuntimeException exception) {
      LOGGER.error("Could not render entropy rift cast post effect", exception);
      closeChain();
      shaderUnavailable = true;
    } finally {
      // PostChain unbinds its output. The HUD still needs the main target and viewport.
      main.bindWrite(true);
    }
  }

  private static float sampleStrength(float partial) {
    if (charging) {
      float progress = previousChargeProgress + (chargeProgress - previousChargeProgress) * partial;
      return chargeStartStrength + (1.0F - chargeStartStrength) * smootherstep(progress);
    }
    return releaseStartStrength * (1.0F - smootherstep((releaseTicks + partial) / RELEASE_TICKS));
  }

  private static float smootherstep(float progress) {
    float t = Math.clamp(progress, 0.0F, 1.0F);
    // Evaluate after frame interpolation, over the whole phase, not once per tick.
    return t * t * t * (10.0F + t * (-15.0F + 6.0F * t));
  }

  private static void resetMotion() {
    charging = false;
    previousChargeProgress = chargeProgress = 0.0F;
    chargeStartStrength = releaseStartStrength = 0.0F;
    releaseTicks = RELEASE_TICKS;
    visualTicks = 0;
  }

  private static void closeChain() {
    if (chain != null) {
      chain.close();
      chain = null;
    }
    chainTarget = null;
    chainWidth = chainHeight = 0;
  }

  @SubscribeEvent
  public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
    event.registerReloadListener(
        (ResourceManagerReloadListener) EntropyRiftCastVisualEvent::onResourceReload);
  }

  private static void onResourceReload(ResourceManager resourceManager) {
    closeChain();
    shaderUnavailable = false;
  }
}
