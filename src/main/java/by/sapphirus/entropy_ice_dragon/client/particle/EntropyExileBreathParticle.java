package by.sapphirus.entropy_ice_dragon.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.NotNull;

/** A mixed-color snow mote for the exile breath's unstable time-line frost. */
public final class EntropyExileBreathParticle extends TextureSheetParticle {
  private static final float[][] PALETTE = {
    {0.035F, 0.12F, 0.16F},
    {0.045F, 0.24F, 0.32F},
    {0.075F, 0.39F, 0.52F},
    {0.16F, 0.56F, 0.70F},
    {0.42F, 0.76F, 0.86F}
  };

  private final SpriteSet sprites;
  private final float baseAlpha;
  private final float rollSpeed;

  private EntropyExileBreathParticle(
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
    this.friction = 0.96F;
    this.gravity = 0.0F;
    this.hasPhysics = false;
    this.lifetime = 11 + this.random.nextInt(8);
    this.quadSize = 0.045F + this.random.nextFloat() * 0.075F;
    this.baseAlpha = 0.72F + this.random.nextFloat() * 0.2F;
    this.alpha = this.baseAlpha;
    this.roll = this.random.nextFloat() * (float) (Math.PI * 2.0);
    this.oRoll = this.roll;
    this.rollSpeed =
        (this.random.nextBoolean() ? 1.0F : -1.0F) * (0.025F + this.random.nextFloat() * 0.04F);

    float[] color = PALETTE[this.random.nextInt(PALETTE.length)];
    float brightness = 0.88F + this.random.nextFloat() * 0.18F;
    this.setColor(
        Math.min(1.0F, color[0] * brightness),
        Math.min(1.0F, color[1] * brightness),
        Math.min(1.0F, color[2] * brightness));
    this.setSpriteFromAge(sprites);
  }

  @Override
  public void tick() {
    super.tick();
    if (this.removed) {
      return;
    }

    float progress = (float) this.age / (float) this.lifetime;
    this.alpha = this.baseAlpha * Math.min(1.0F, (1.0F - progress) * 3.0F);
    this.oRoll = this.roll;
    this.roll += this.rollSpeed;
    this.yd += Math.sin((this.age + this.roll) * 0.55F) * 0.0015F;
    this.setSpriteFromAge(this.sprites);
  }

  @Override
  public int getLightColor(float partialTick) {
    return 240;
  }

  @Override
  public @NotNull ParticleRenderType getRenderType() {
    return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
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
      return new EntropyExileBreathParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
    }
  }
}
