package by.sapphirus.entropy_ice_dragon.client.event;

import by.dragonsurvivalteam.dragonsurvival.registry.attachments.MagicData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.ability.DragonAbilityInstance;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.entity.client.EntropyOrderMissileChargeRenderer;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

/** Stateless charging presentation: cancelling a cast immediately stops emission. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyOrderMissileCastVisualEvent {
  private static final ResourceLocation ABILITY =
      Entropy_ice_dragon.dragonSurvivalId("entropy_order_missile");
  private static final int CAST_TICKS = 20;
  private static final DustParticleOptions ORDER_DUST =
      new DustParticleOptions(new Vector3f(0.40F, 0.80F, 1.0F), 0.45F);
  private static final DustParticleOptions CHAOS_DUST =
      new DustParticleOptions(new Vector3f(0.49F, 0.25F, 0.87F), 0.45F);

  private EntropyOrderMissileCastVisualEvent() {}

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    ClientLevel level = minecraft.level;
    Player observer = minecraft.player;
    if (level == null || observer == null || minecraft.isPaused()) {
      return;
    }
    for (Player player : level.players()) {
      if (!player.isAlive()
          || player.isRemoved()
          || player.isSpectator()
          || player.isInvisibleTo(observer)
          || player.distanceToSqr(observer) > 64.0 * 64.0
          || !PlayerUtil.playerIsEntropyIceDragon(player)) {
        continue;
      }
      DragonAbilityInstance ability = MagicData.getData(player).getCurrentlyCasting();
      if (ability == null || !ABILITY.equals(ability.location())) {
        continue;
      }
      int tick = ability.getCurrentTick();
      if (tick <= 0 || tick >= CAST_TICKS) {
        continue;
      }
      emitCharge(level, player, tick);
    }
  }

  private static void emitCharge(ClientLevel level, Player player, int tick) {
    Vec3 forward = player.getLookAngle().normalize();
    Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0));
    if (right.lengthSqr() < 1.0E-6) {
      right = new Vec3(1.0, 0.0, 0.0);
    } else {
      right = right.normalize();
    }
    Vec3 up = right.cross(forward).normalize();
    double scale = Math.clamp(player.getScale(), 0.5F, 3.0F);
    Vec3 mouth = EntropyOrderMissileChargeRenderer.mouth(player, 1.0F, forward);
    double progress = (double) tick / CAST_TICKS;
    double radius = (0.42 * (1.0 - progress) + 0.08) * scale;
    DustParticleOptions dust =
        EntropyAttachmentHandler.getEntropy(player) >= 12.0 ? CHAOS_DUST : ORDER_DUST;
    for (int arm = 0; arm < 3; arm++) {
      double angle = tick * 0.52 + arm * Math.PI * 2.0 / 3.0;
      Vec3 radial = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
      Vec3 point = mouth.add(radial.scale(radius));
      Vec3 motion = radial.scale(-0.018).add(forward.scale(0.008));
      level.addParticle(dust, point.x, point.y, point.z, motion.x, motion.y, motion.z);
    }
  }
}
