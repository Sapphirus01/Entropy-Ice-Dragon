package by.sapphirus.entropy_ice_dragon.client.event;

import by.dragonsurvivalteam.dragonsurvival.server.handlers.ServerFlightHandler;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.service.EntropyIceStackService;
import by.sapphirus.entropy_ice_dragon.service.EntropyVisualStateService;
import by.sapphirus.entropy_ice_dragon.service.EntropyVisualStateService.PassiveAbilityVisual;
import by.sapphirus.entropy_ice_dragon.utils.DragonVisualScale;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

/** Bounded client presentation for passive entropy-ice abilities and species state. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyPassiveVisualEvent {
  private static final TagKey<Block> MANA_SOURCES =
      TagKey.create(Registries.BLOCK, Entropy_ice_dragon.addonId("entropy_ice_mana_sources"));

  private static final DustParticleOptions LOW_DUST =
      new DustParticleOptions(new Vector3f(0.72F, 0.94F, 1.0F), 0.55F);
  private static final DustParticleOptions MEDIUM_DUST =
      new DustParticleOptions(new Vector3f(0.16F, 0.42F, 0.88F), 0.58F);
  private static final DustParticleOptions HIGH_DUST =
      new DustParticleOptions(new Vector3f(0.42F, 0.06F, 0.60F), 0.62F);

  private EntropyPassiveVisualEvent() {}

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    ClientLevel level = minecraft.level;
    Player observer = minecraft.player;
    if (level == null || observer == null || minecraft.isPaused()) {
      return;
    }

    for (Player player : level.players()) {
      if (!isVisibleEntropyDragon(player, observer)) {
        continue;
      }
      double entropy = EntropyAttachmentHandler.getEntropy(player);
      spawnEntropyState(level, player, entropy);
      spawnCoreWarning(level, player, entropy);
      spawnEntropyIceOrbit(level, player, entropy);
      spawnManaAbsorption(level, player);
      spawnOrderFeedback(level, player, entropy);
      spawnClawTrail(level, player, entropy);
      spawnFlightTrail(level, player, entropy);
      spawnSpinTrail(level, player, entropy);
    }
  }

  private static void spawnEntropyState(ClientLevel level, Player player, double entropy) {
    DustParticleOptions dust = dustForEntropy(player, entropy);
    Vec3 center = bodyCenter(player);
    double coreThreshold = EntropyVisualStateService.coreThreshold(player);
    double rangeMultiplier = DragonVisualScale.particleRangeMultiplier(player);
    // Choose the entropy band before its emission cadence; a skipped low-entropy tick must not
    // fall through to the high-entropy presentation.
    if (entropy < EntropyAttachmentHandler.LOW_ENTROPY_LIMIT) {
      if (player.tickCount % DragonVisualScale.particleInterval(player, 20) == 0) {
        spawnRadialMotion(
            level, center, dust, player.tickCount * 0.17, 0.9 * rangeMultiplier, true);
      }
    } else if (entropy <= coreThreshold) {
      if (player.tickCount % DragonVisualScale.particleInterval(player, 26) == 0) {
        spawnRadialMotion(
            level, center, dust, player.tickCount * 0.13, 0.65 * rangeMultiplier, false);
      }
    } else if (player.tickCount % DragonVisualScale.particleInterval(player, 8) == 0) {
      spawnRadialMotion(
          level, center, dust, player.tickCount * 0.21, 0.75 * rangeMultiplier, false);
      spawnRadialMotion(
          level,
          center,
          HIGH_DUST,
          player.tickCount * 0.21 + Math.PI,
          0.95 * rangeMultiplier,
          false);
    }

    if ((entropy < 7.0 || entropy > coreThreshold)
        && player.tickCount % DragonVisualScale.particleInterval(player, 30) == 0) {
      boolean inward = entropy < 7.0;
      int particleCount = DragonVisualScale.particleCount(player, 6);
      for (int index = 0; index < particleCount; index++) {
        spawnRadialMotion(
            level,
            center,
            inward ? LOW_DUST : HIGH_DUST,
            index * Math.PI * 2.0 / particleCount,
            1.05 * rangeMultiplier,
            inward);
      }
    }
  }

  private static void spawnCoreWarning(ClientLevel level, Player player, double entropy) {
    if (!hasAbility(player, PassiveAbilityVisual.CORE)) {
      return;
    }
    double distance = EntropyVisualStateService.coreThreshold(player) - entropy;
    if (distance > 4.0) {
      return;
    }
    int interval =
        DragonVisualScale.particleInterval(
            player, Math.clamp(5 + (int) Math.ceil(Math.max(0.0, distance) * 5.0), 5, 25));
    if (player.tickCount % interval != 0) {
      return;
    }
    Vec3 chest = bodyCenter(player).add(0.0, player.getBbHeight() * 0.12, 0.0);
    double angle = player.tickCount * 0.37;
    level.addParticle(
        HIGH_DUST,
        chest.x,
        chest.y,
        chest.z,
        Math.cos(angle) * 0.025,
        0.012,
        Math.sin(angle) * 0.025);
  }

  private static void spawnEntropyIceOrbit(ClientLevel level, Player player, double entropy) {
    int stacks = EntropyVisualStateService.entropyIceStacks(player);
    if (stacks <= 0 || player.tickCount % DragonVisualScale.particleInterval(player, 4) != 0) {
      return;
    }
    DustParticleOptions dust = dustForEntropy(player, entropy);
    int maximumStacks = EntropyIceStackService.getMaximumStacks();
    int count =
        DragonVisualScale.particleCount(player, Math.clamp(1 + stacks * 6 / maximumStacks, 1, 7));
    int outerOrbitThreshold = (maximumStacks + 1) / 2;
    double radius =
        Math.max(
            0.55 * DragonVisualScale.particleRangeMultiplier(player), player.getBbWidth() * 0.65);
    for (int index = 0; index < count; index++) {
      double angle = player.tickCount * 0.10 + index * Math.PI * 2.0 / count;
      double y = player.getY() + player.getBbHeight() * (0.28 + (index % 3) * 0.2);
      level.addParticle(
          dust,
          player.getX() + Math.cos(angle) * radius,
          y,
          player.getZ() + Math.sin(angle) * radius,
          0.0,
          0.005,
          0.0);
      if (stacks >= outerOrbitThreshold && (index & 1) == 0) {
        double outerAngle = -player.tickCount * 0.075 + index * Math.PI * 2.0 / count;
        level.addParticle(
            dust,
            player.getX() + Math.cos(outerAngle) * radius * 1.45,
            player.getY() + player.getBbHeight() * (0.38 + (index % 2) * 0.28),
            player.getZ() + Math.sin(outerAngle) * radius * 1.45,
            0.0,
            0.006,
            0.0);
      }
    }
  }

  private static void spawnManaAbsorption(ClientLevel level, Player player) {
    if (!hasAbility(player, PassiveAbilityVisual.MAGIC)
        || player.tickCount % DragonVisualScale.particleInterval(player, 6) != 0) {
      return;
    }
    BlockPos below = player.getBlockPosBelowThatAffectsMyMovement();
    if (!level.getBlockState(below).is(MANA_SOURCES)
        && !level.getBlockState(player.blockPosition()).is(MANA_SOURCES)) {
      return;
    }
    double angle = player.tickCount * 0.31;
    double rangeMultiplier = DragonVisualScale.particleRangeMultiplier(player);
    Vec3 start =
        new Vec3(
            player.getX() + Math.cos(angle) * 0.55 * rangeMultiplier,
            player.getY() + 0.08,
            player.getZ() + Math.sin(angle) * 0.55 * rangeMultiplier);
    Vec3 velocity = bodyCenter(player).subtract(start).normalize().scale(0.045 * rangeMultiplier);
    level.addParticle(LOW_DUST, start.x, start.y, start.z, velocity.x, velocity.y, velocity.z);
    level.addParticle(
        ParticleTypes.SNOWFLAKE, start.x, start.y, start.z, velocity.x, velocity.y, velocity.z);
  }

  private static void spawnOrderFeedback(ClientLevel level, Player player, double entropy) {
    if (!hasAbility(player, PassiveAbilityVisual.ORDER)
        || player.tickCount % DragonVisualScale.particleInterval(player, 34) != 0) {
      return;
    }
    int skillLevel = EntropyVisualStateService.orderAbilityLevel(player);
    int threshold = 2 + 2 * skillLevel;
    if (entropy < threshold || entropy >= 20.0 - threshold) {
      boolean ordered = entropy < threshold;
      Vec3 center = bodyCenter(player);
      int particleCount = DragonVisualScale.particleCount(player, 5);
      double radius = 0.8 * DragonVisualScale.particleRangeMultiplier(player);
      for (int index = 0; index < particleCount; index++) {
        spawnRadialMotion(
            level,
            center,
            ordered ? LOW_DUST : HIGH_DUST,
            index * Math.PI * 2.0 / particleCount,
            radius,
            ordered);
      }
    }
  }

  private static void spawnClawTrail(ClientLevel level, Player player, double entropy) {
    if (!hasAbility(player, PassiveAbilityVisual.CLAW)
        || !player.swinging
        || player.swingTime != 1) {
      return;
    }
    Vec3 look = player.getLookAngle();
    Vec3 side = new Vec3(-look.z, 0.0, look.x).normalize();
    double rangeMultiplier = DragonVisualScale.particleRangeMultiplier(player);
    Vec3 center =
        bodyCenter(player).add(look.scale(Math.max(0.8 * rangeMultiplier, player.getBbWidth())));
    int particleCount = DragonVisualScale.particleCount(player, 5);
    for (int index = 0; index < particleCount; index++) {
      double offset = particleCount == 1 ? 0.0 : (index / (double) (particleCount - 1)) * 2.0 - 1.0;
      Vec3 position =
          center
              .add(side.scale(offset * 0.36 * rangeMultiplier))
              .add(0.0, offset * 0.16 * rangeMultiplier, 0.0);
      level.addParticle(
          dustForEntropy(player, entropy),
          position.x,
          position.y,
          position.z,
          look.x * 0.04,
          look.y * 0.04,
          look.z * 0.04);
    }
  }

  private static void spawnFlightTrail(ClientLevel level, Player player, double entropy) {
    if (!hasAbility(player, PassiveAbilityVisual.WINGS)
        || (!ServerFlightHandler.isFlying(player) && !ServerFlightHandler.isGliding(player))
        || player.tickCount % DragonVisualScale.particleInterval(player, 3) != 0) {
      return;
    }
    Vec3 movement = player.getDeltaMovement();
    Vec3 horizontal = new Vec3(movement.x, 0.0, movement.z);
    if (horizontal.lengthSqr() < 1.0E-6) {
      Vec3 look = player.getLookAngle();
      horizontal = new Vec3(look.x, 0.0, look.z);
    }
    if (horizontal.lengthSqr() < 1.0E-6) {
      return;
    }
    double rangeMultiplier = DragonVisualScale.particleRangeMultiplier(player);
    Vec3 back = horizontal.normalize().scale(-0.75 * rangeMultiplier);
    Vec3 side =
        new Vec3(-back.z, 0.0, back.x)
            .normalize()
            .scale(Math.max(0.55 * rangeMultiplier, player.getBbWidth() * 0.55));
    Vec3 center = bodyCenter(player).add(back).add(0.0, player.getBbHeight() * 0.08, 0.0);
    for (int sign : new int[] {-1, 1}) {
      Vec3 position = center.add(side.scale(sign));
      level.addParticle(
          dustForEntropy(player, entropy),
          position.x,
          position.y,
          position.z,
          back.x * 0.035,
          -0.01,
          back.z * 0.035);
    }
  }

  private static void spawnSpinTrail(ClientLevel level, Player player, double entropy) {
    if (!hasAbility(player, PassiveAbilityVisual.SPIN) || !ServerFlightHandler.isSpin(player)) {
      return;
    }
    double radius =
        Math.max(
            0.65 * DragonVisualScale.particleRangeMultiplier(player), player.getBbWidth() * 0.75);
    double baseAngle = player.tickCount * 0.75;
    int particleCount = DragonVisualScale.particleCount(player, 3);
    for (int index = 0; index < particleCount; index++) {
      double angle = baseAngle + index * Math.PI * 2.0 / particleCount;
      double heightFraction = particleCount == 1 ? 0.5 : 0.32 + index * 0.36 / (particleCount - 1);
      level.addParticle(
          dustForEntropy(player, entropy),
          player.getX() + Math.cos(angle) * radius,
          player.getY() + player.getBbHeight() * heightFraction,
          player.getZ() + Math.sin(angle) * radius,
          -Math.sin(angle) * 0.07,
          0.0,
          Math.cos(angle) * 0.07);
    }
  }

  private static void spawnRadialMotion(
      ClientLevel level,
      Vec3 center,
      DustParticleOptions dust,
      double angle,
      double radius,
      boolean inward) {
    Vec3 position =
        center.add(
            Math.cos(angle) * radius,
            Math.sin(angle * 0.7) * radius / 3.0,
            Math.sin(angle) * radius);
    Vec3 direction = inward ? center.subtract(position) : position.subtract(center);
    if (direction.lengthSqr() > 1.0E-8) {
      direction = direction.normalize().scale(0.035);
    }
    level.addParticle(
        dust, position.x, position.y, position.z, direction.x, direction.y, direction.z);
  }

  private static Vec3 bodyCenter(Player player) {
    return player.position().add(0.0, player.getBbHeight() * 0.5, 0.0);
  }

  private static DustParticleOptions dustForEntropy(Player player, double entropy) {
    double value = EntropyAttachmentHandler.clamp(entropy);
    double threshold = EntropyVisualStateService.coreThreshold(player);
    if (value == EntropyAttachmentHandler.MIN_ENTROPY) {
      return LOW_DUST;
    }
    if (value == threshold) {
      return MEDIUM_DUST;
    }
    if (value == EntropyAttachmentHandler.MAX_ENTROPY) {
      return HIGH_DUST;
    }
    if (value <= threshold) {
      float blend = (float) (value / threshold);
      return new DustParticleOptions(
          new Vector3f(0.72F, 0.94F, 1.0F).lerp(new Vector3f(0.16F, 0.42F, 0.88F), blend),
          0.55F + 0.03F * blend);
    }
    float blend =
        (float) ((value - threshold) / (EntropyAttachmentHandler.MAX_ENTROPY - threshold));
    return new DustParticleOptions(
        new Vector3f(0.16F, 0.42F, 0.88F).lerp(new Vector3f(0.42F, 0.06F, 0.60F), blend),
        0.58F + 0.04F * blend);
  }

  private static boolean hasAbility(Player player, PassiveAbilityVisual visual) {
    return EntropyVisualStateService.hasAbilityVisual(player, visual);
  }

  private static boolean isVisibleEntropyDragon(Player player, Player observer) {
    return player.isAlive()
        && !player.isRemoved()
        && !player.isInvisibleTo(observer)
        && !player.hasEffect(EIDEffects.EXILE_EFFECT)
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }
}
