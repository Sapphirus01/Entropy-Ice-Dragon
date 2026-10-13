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
    {0.06F, 0.28F, 0.42F},
    {0.06F, 0.40F, 0.58F},
    {0.08F, 0.54F, 0.72F},
    {0.14F, 0.68F, 0.84F},
    {0.30F, 0.78F, 0.92F}
  };

  private final SpriteSet sprites;
  private final float baseQuadSize;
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
    this.baseQuadSize = 0.075F + this.random.nextFloat() * 0.085F;
    this.quadSize = this.baseQuadSize * 0.25F;
    this.alpha = 1.0F;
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
    float endVisibility = smooth(Math.min(1.0F, (1.0F - progress) / 0.4F));
    this.alpha = 1.0F;
    this.quadSize = getQuadSize(0.0F);
    this.oRoll = this.roll;
    this.roll += this.rollSpeed * endVisibility;
    this.yd += Math.sin((this.age + this.roll) * 0.55F) * 0.0015F * endVisibility;
    this.setSpriteFromAge(this.sprites);
  }

  @Override
  public float getQuadSize(float partialTick) {
    float elapsed = Math.clamp(this.age + partialTick, 0.0F, (float) this.lifetime);
    float progress = elapsed / this.lifetime;
    float entry = smooth(Math.min(1.0F, elapsed / 3.0F));
    float exit = smooth(Math.min(1.0F, (1.0F - progress) / 0.4F));
    return this.baseQuadSize * (0.25F + 0.75F * entry) * (0.85F + 0.25F * progress) * exit;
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
    // Keep the mote in Photon's cutout particle path and fade it by size instead of low alpha.
    return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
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
