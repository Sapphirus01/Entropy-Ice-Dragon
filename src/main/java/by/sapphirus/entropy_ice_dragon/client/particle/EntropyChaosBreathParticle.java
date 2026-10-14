package by.sapphirus.entropy_ice_dragon.client.particle;

import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import by.sapphirus.entropy_ice_dragon.service.EntropyVisualStateService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

/** A shader-visible breath mote whose color follows the active caster's synchronized entropy. */
public final class EntropyChaosBreathParticle extends TextureSheetParticle {
  private static final double CASTER_SEARCH_RADIUS = 48.0;

  private final SpriteSet sprites;
  private final float targetRed;
  private final float targetGreen;
  private final float targetBlue;
  private final float baseQuadSize;
  private final float rollSpeed;

  private EntropyChaosBreathParticle(
      ClientLevel level,
      double x,
      double y,
      double z,
      double xSpeed,
      double ySpeed,
      double zSpeed,
      SpriteSet sprites) {
    super(level, x, y, z, xSpeed, ySpeed, zSpeed);
    this.sprites = sprites;
    this.xd = xSpeed;
    this.yd = ySpeed;
    this.zd = zSpeed;
    this.friction = 0.94F;
    this.gravity = 0.0F;
    this.hasPhysics = false;
    this.lifetime = 20 + this.random.nextInt(11);
    this.baseQuadSize = 0.16F + this.random.nextFloat() * 0.14F;
    this.quadSize = this.baseQuadSize * 0.2F;
    this.alpha = 1.0F;
    this.roll = this.random.nextFloat() * (float) (Math.PI * 2.0);
    this.oRoll = this.roll;
    this.rollSpeed =
        (this.random.nextBoolean() ? 1.0F : -1.0F) * (0.015F + this.random.nextFloat() * 0.025F);

    Player caster = findCaster(level, x, y, z);
    float[] color =
        colorForEntropy(
            caster == null
                ? 0.0
                : EntropyFoodService.breathEntropy(
                    caster, EntropyAttachmentHandler.getEntropy(caster)));
    float brightness = 0.9F + this.random.nextFloat() * 0.1F;
    this.targetRed = color[0] * brightness;
    this.targetGreen = color[1] * brightness;
    this.targetBlue = color[2] * brightness;
    this.setColor(this.targetRed, this.targetGreen, this.targetBlue);
    this.setSpriteFromAge(sprites);
  }

  @Override
  public void tick() {
    super.tick();
    if (this.removed) {
      return;
    }

    float progress = (float) this.age / (float) this.lifetime;
    float endVisibility = smooth(Math.min(1.0F, (1.0F - progress) / 0.4F));
    this.alpha = 1.0F;
    this.quadSize = getQuadSize(0.0F);
    this.oRoll = this.roll;
    this.roll += this.rollSpeed * endVisibility;
    this.friction = 0.89F + 0.05F * endVisibility;
    this.setSpriteFromAge(this.sprites);
  }

  @Override
  public float getQuadSize(float partialTick) {
    float elapsed = Math.clamp(this.age + partialTick, 0.0F, (float) this.lifetime);
    float progress = elapsed / this.lifetime;
    float entry = smooth(Math.min(1.0F, elapsed / 3.0F));
    float exit = smooth(Math.min(1.0F, (1.0F - progress) / 0.4F));
    return this.baseQuadSize * (0.2F + 0.8F * entry) * (0.65F + 0.55F * progress) * exit;
  }

  private static float smooth(float progress) {
    return progress * progress * (3.0F - 2.0F * progress);
  }

  @Override
  public int getLightColor(float partialTick) {
    return 0xF000F0;
  }

  @Override
  public @NotNull ParticleRenderType getRenderType() {
    // Photon premultiplies translucent particle colors by alpha; size handles the fade instead.
    return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
  }

  private static Player findCaster(ClientLevel level, double x, double y, double z) {
    double maximumDistanceSqr = CASTER_SEARCH_RADIUS * CASTER_SEARCH_RADIUS;
    Player nearestCaster = null;
    double nearestDistanceSqr = maximumDistanceSqr;
    Player nearestActiveCaster = null;
    double nearestActiveDistanceSqr = maximumDistanceSqr;

    for (Player candidate : level.players()) {
      if (!candidate.isAlive()
          || candidate.isRemoved()
          || candidate.isSpectator()
          || !PlayerUtil.playerIsEntropyIceDragon(candidate)) {
        continue;
      }
      double distanceSqr = candidate.distanceToSqr(x, y, z);
      if (!Double.isFinite(distanceSqr) || distanceSqr > maximumDistanceSqr) {
        continue;
      }
      if (distanceSqr < nearestDistanceSqr) {
        nearestCaster = candidate;
        nearestDistanceSqr = distanceSqr;
      }
      if (EntropyVisualStateService.isChaosBreathActive(candidate)
          && distanceSqr < nearestActiveDistanceSqr) {
        nearestActiveCaster = candidate;
        nearestActiveDistanceSqr = distanceSqr;
      }
    }
    return nearestActiveCaster != null ? nearestActiveCaster : nearestCaster;
  }

  private static float[] colorForEntropy(double entropy) {
    double clamped = EntropyAttachmentHandler.clamp(entropy);
    if (clamped < 8.0) {
      return interpolate(clamped / 8.0, 0.34F, 0.76F, 1.0F, 0.22F, 0.56F, 0.98F);
    }
    if (clamped < 14.0) {
      return interpolate((clamped - 8.0) / 6.0, 0.22F, 0.56F, 0.98F, 0.10F, 0.32F, 0.78F);
    }
    return interpolate((clamped - 14.0) / 6.0, 0.10F, 0.32F, 0.78F, 0.46F, 0.04F, 0.58F);
  }

  private static float[] interpolate(
      double progress,
      float startRed,
      float startGreen,
      float startBlue,
      float endRed,
      float endGreen,
      float endBlue) {
    float amount = (float) Math.clamp(progress, 0.0, 1.0);
    return new float[] {
      lerp(amount, startRed, endRed),
      lerp(amount, startGreen, endGreen),
      lerp(amount, startBlue, endBlue)
    };
  }

  private static float lerp(float amount, float start, float end) {
    return start + amount * (end - start);
  }

  public static final class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;

    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }

    @Override
    public Particle createParticle(
        @NotNull SimpleParticleType type,
        @NotNull ClientLevel level,
        double x,
        double y,
        double z,
        double xSpeed,
        double ySpeed,
        double zSpeed) {
      return new EntropyChaosBreathParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
    }
  }
}
