package by.sapphirus.entropy_ice_dragon.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.NotNull;

public class FadeInSnowflakeParticle extends TextureSheetParticle {
  private final float fadeInTicks = 40.0f; // 淡入持续时间
  private final float fadeOutTicks = 20.0f; // 新增：淡出持续时间

  protected FadeInSnowflakeParticle(
      ClientLevel level,
      double x,
      double y,
      double z,
      double xSpeed,
      double ySpeed,
      double zSpeed,
      SpriteSet spriteSet) {
    super(level, x, y, z, xSpeed, ySpeed, zSpeed);
    this.lifetime = 80; // 粒子总存活时间
    this.alpha = 0.0f; // 初始透明度为0
    this.pickSprite(spriteSet);
    this.xd = xSpeed;
    this.yd = ySpeed;
    this.zd = zSpeed;
    this.quadSize = 0.1F * (this.random.nextFloat() * random.nextFloat() * 6.0F + 1.0F);
    this.gravity = 0f;
  }

  @Override
  public void tick() {
    super.tick();

    // 1. 淡入阶段
    if (this.age < fadeInTicks) {
      this.alpha = (float) this.age / fadeInTicks;
    }
    // 2. 淡出阶段 (如果是最后 fadeOutTicks 时间内)
    else if (this.age > this.lifetime - fadeOutTicks) {
      float remainingTicks = this.lifetime - this.age;
      this.alpha = remainingTicks / fadeOutTicks;
    }
    // 3. 正常显示阶段
    else {
      this.alpha = 1.0f;
    }
  }

  @Override
  public @NotNull ParticleRenderType getRenderType() {
    return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
  }

  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet spriteSet;

    public Provider(SpriteSet spriteSet) {
      this.spriteSet = spriteSet;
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
      return new FadeInSnowflakeParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
    }
  }
}
