package by.sapphirus.entropy_ice_dragon.service;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Ingredient processing shares the real breath pulse and its food-locked phase. */
public final class EntropyFoodProductionService {
  private static final String LAST_PROCESSED = Entropy_ice_dragon.MODID + ":last_food_processing";
  private static final int MAXIMUM_CONVERSIONS = 4;
  private static final int MAXIMUM_CANDIDATES = 64;
  private static final int ENTITY_COOLDOWN_TICKS = 20;

  private EntropyFoodProductionService() {}

  public static void processPulse(
      ServerPlayer player, EntropyBreathCone cone, EntropyChaosBreathService.EntropyBand band) {
    if (band != EntropyChaosBreathService.EntropyBand.LOW) {
      return;
    }
    ServerLevel level = player.serverLevel();
    long now = level.getGameTime();
    int converted = 0;
    int candidates = 0;
    for (ItemEntity source : level.getEntitiesOfClass(ItemEntity.class, cone.bounds())) {
      if (converted >= MAXIMUM_CONVERSIONS) {
        break;
      }
      ItemStack input = source.getItem();
      Item outputItem =
          input.is(Items.HONEY_BOTTLE)
              ? EIDItems.FROST_HONEY.get()
              : input.is(Items.ECHO_SHARD) ? EIDItems.ECHO_ICE_MARROW.get() : null;
      if (outputItem == null) {
        continue;
      }
      if (++candidates > MAXIMUM_CANDIDATES) {
        break;
      }
      if (!source.isAlive()
          || !source.onGround()
          || !cone.contains(source.position())
          || !canProcess(player, source)
          || !hasLineOfSight(player, cone.origin(), source.position())) {
        continue;
      }
      CompoundTag data = source.getPersistentData();
      if (data.contains(LAST_PROCESSED)
          && now - data.getLong(LAST_PROCESSED) < ENTITY_COOLDOWN_TICKS) {
        continue;
      }

      // Spawn exactly one output first; a cancelled spawn must not consume the ingredient.
      ItemEntity output =
          new ItemEntity(
              level, source.getX(), source.getY() + 0.1, source.getZ(), new ItemStack(outputItem));
      output.setTarget(source.getTarget());
      output.setThrower(player);
      output.setDefaultPickUpDelay();
      output.setDeltaMovement(0, 0.08, 0);
      if (!level.addFreshEntity(output)) {
        continue;
      }
      boolean returnBottle = input.is(Items.HONEY_BOTTLE);
      source.setItem(input.copyWithCount(input.getCount() - 1));
      data.putLong(LAST_PROCESSED, now);
      if (source.getItem().isEmpty()) {
        source.discard();
      }
      if (returnBottle) {
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        if (!player.getInventory().add(bottle)) {
          player.drop(bottle, false);
        }
      }
      level.sendParticles(
          ParticleTypes.SNOWFLAKE,
          output.getX(),
          output.getY() + 0.15,
          output.getZ(),
          8,
          0.15,
          0.12,
          0.15,
          0.015);
      converted++;
    }
  }

  private static boolean canProcess(ServerPlayer player, ItemEntity item) {
    UUID target = item.getTarget();
    if (target != null && !target.equals(player.getUUID())) {
      return false;
    }
    // getOwner() alone loses the thrower when that player is offline or in another dimension.
    CompoundTag saved = item.saveWithoutId(new CompoundTag());
    return !saved.hasUUID("Thrower") || saved.getUUID("Thrower").equals(player.getUUID());
  }

  private static boolean hasLineOfSight(ServerPlayer player, Vec3 origin, Vec3 target) {
    return player
            .level()
            .clip(
                new ClipContext(
                    origin, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
            .getType()
        == HitResult.Type.MISS;
  }
}
