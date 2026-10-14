package by.sapphirus.entropy_ice_dragon.client.event;

import by.dragonsurvivalteam.dragonsurvival.client.render.ClientDragonRenderer;
import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonRenderer;
import by.dragonsurvivalteam.dragonsurvival.common.entity.DragonEntity;
import by.dragonsurvivalteam.dragonsurvival.common.handlers.DragonFoodHandler;
import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyAttachmentHandler;
import by.sapphirus.entropy_ice_dragon.attachment.EntropyExperienceView;
import by.sapphirus.entropy_ice_dragon.effect.EIDEffects;
import by.sapphirus.entropy_ice_dragon.network.EntropyMealVisualPayload.MealTone;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService;
import by.sapphirus.entropy_ice_dragon.service.EntropyFoodService.FoodProfile;
import by.sapphirus.entropy_ice_dragon.service.EntropyVisualStateService;
import by.sapphirus.entropy_ice_dragon.utils.PlayerUtil;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Vector3f;

/** Sparse local accents; no model transforms, gameplay state, or first-person obstruction. */
@EventBusSubscriber(modid = Entropy_ice_dragon.MODID, value = Dist.CLIENT)
public final class EntropyBodyFeedbackEvent {
  private static final int MEAL_PULSE_TICKS = 12;
  private static final double MAX_DISTANCE_SQUARED = 48.0 * 48.0;
  private static final Map<UUID, Feedback> FEEDBACK = new HashMap<>();
  private static ClientLevel trackedLevel;

  private EntropyBodyFeedbackEvent() {}

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    Minecraft minecraft = Minecraft.getInstance();
    ClientLevel level = minecraft.level;
    enterWorld(level);
    if (level == null || minecraft.player == null) {
      FEEDBACK.clear();
      return;
    }
    if (minecraft.isPaused()) {
      return;
    }
    long now = level.getGameTime();
    Set<UUID> visible = new HashSet<>();
    for (Player player : level.players()) {
      if (!isVisible(player, minecraft)) {
        continue;
      }
      visible.add(player.getUUID());
      Feedback feedback = feedback(player);
      feedback.entropy += (EntropyAttachmentHandler.getEntropy(player) - feedback.entropy) * 0.18;
      feedback.pressure += (pressure(player, minecraft.player) - feedback.pressure) * 0.15;
      emit(level, player, feedback, now);
    }
    FEEDBACK.keySet().removeIf(id -> !visible.contains(id));
  }

  /** Dragon Survival renders the dragon during Pre, then cancels the vanilla player renderer. */
  @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
  public static void onRenderedPlayer(RenderPlayerEvent.Pre event) {
    Minecraft minecraft = Minecraft.getInstance();
    enterWorld(minecraft.level);
    Player player = event.getEntity();
    if (!isVisible(player, minecraft)) {
      return;
    }
    DragonEntity dragon = ClientDragonRenderer.getDragon(player);
    if (dragon == null || dragon.renderingWasCancelled) {
      return;
    }
    Map<String, Vec3> bones = DragonRenderer.BONE_POSITIONS.get(dragon.getId());
    Feedback feedback = feedback(player);
    // DS 2.0.51 stores world positions minus its model offset, keyed by dragon entity ID.
    // Its default cache contains only BreathSource. Do not assume other skins expose body bones.
    feedback.chest = bone(bones, player, "chest", "body", "torso");
    feedback.leftWing = bone(bones, player, "leftwingroot", "wingrootleft", "leftwing", "wingleft");
    feedback.rightWing =
        bone(bones, player, "rightwingroot", "wingrootright", "rightwing", "wingright");
    feedback.tail = bone(bones, player, "tail1", "tailroot", "tail", "tailbase");
    feedback.boneOrigin = player.position();
    feedback.boneTick = player.level().getGameTime();
  }

  /**
   * Called only by the server-confirmed meal packet; local Finish does not reach other observers.
   */
  public static void onMealCompleted(Player player, MealTone tone) {
    Minecraft minecraft = Minecraft.getInstance();
    enterWorld(minecraft.level);
    if (!isVisible(player, minecraft)) {
      return;
    }
    Feedback feedback = feedback(player);
    feedback.mealColor = colorForTone(tone);
    feedback.mealEnd = player.level().getGameTime() + MEAL_PULSE_TICKS;
  }

  private static void emit(ClientLevel level, Player player, Feedback feedback, long now) {
    Vec3 forward = Vec3.directionFromRotation(0.0F, player.yBodyRot);
    Vec3 side = new Vec3(-forward.z, 0.0, forward.x);
    double size = Math.clamp(player.getBbWidth(), 0.3, 5.0);
    Vec3 chestFallback =
        player
            .position()
            .add(0.0, player.getBbHeight() * 0.57, 0.0)
            .add(forward.scale(size * 0.18));
    Vec3 chest = anchor(feedback.chest, chestFallback, player, feedback, now);
    double phase = now * 0.16 + player.getId() * 0.73;
    long cadence = now + player.getId();

    // Each branch emits at most two particles. Eating replaces ambient emissions for this tick.
    if (feedback.mealEnd > now) {
      if (Math.floorMod(cadence, 3) == 0) {
        double remaining = (feedback.mealEnd - now) / (double) MEAL_PULSE_TICKS;
        double radius = size * (0.12 + remaining * 0.28);
        for (int sign : new int[] {-1, 1}) {
          Vec3 start = chest.add(side.scale(sign * radius)).add(0.0, 0.06 * remaining, 0.0);
          particle(level, feedback.mealColor, start, chest.subtract(start).scale(0.12), 0.46F);
        }
      }
      return;
    }
    FoodProfile food = player.isUsingItem() ? meal(player, player.getUseItem()) : null;
    if (food != null) {
      feedback.mealColor = colorForMeal(food);
      if (Math.floorMod(cadence, 8) == 0) {
        Vec3 start =
            chest.add(side.scale(Math.cos(phase) * size * 0.27)).add(0.0, size * 0.13, 0.0);
        particle(level, feedback.mealColor, start, chest.subtract(start).scale(0.07), 0.40F);
      }
      return;
    }
    if (Math.floorMod(cadence, 10) != 0) {
      return;
    }
    Vector3f color = colorForEntropy(player, feedback.entropy);
    int region = Math.floorMod(cadence / 10, 3);
    if (region == 0) {
      // Pressure changes the amplitude, not the phase: changing pressure cannot jump the pulse.
      double radius = size * (0.10 + 0.035 * (1.0 + feedback.pressure * 0.7) * Math.sin(phase));
      Vec3 start =
          chest.add(side.scale(Math.cos(phase) * radius)).add(0.0, Math.sin(phase) * radius, 0.0);
      particle(level, color, start, new Vec3(0.0, 0.004 + feedback.pressure * 0.008, 0.0), 0.42F);
    } else if (region == 1) {
      for (int sign : new int[] {-1, 1}) {
        Vec3 fallback =
            chestFallback.add(side.scale(sign * size * 0.42)).subtract(forward.scale(size * 0.16));
        Vec3 wing =
            anchor(
                sign < 0 ? feedback.leftWing : feedback.rightWing, fallback, player, feedback, now);
        particle(level, color, wing, side.scale(sign * 0.012).add(0.0, 0.004, 0.0), 0.36F);
      }
    } else {
      Vec3 fallback =
          player
              .position()
              .add(0.0, player.getBbHeight() * 0.35, 0.0)
              .subtract(forward.scale(size * 0.70));
      Vec3 tail = anchor(feedback.tail, fallback, player, feedback, now);
      particle(level, color, tail, forward.scale(-0.012).add(0.0, 0.005, 0.0), 0.36F);
    }
  }

  private static FoodProfile meal(Player player, ItemStack stack) {
    if (stack.isEmpty()) {
      return null;
    }
    UseAnim animation = stack.getUseAnimation();
    // DS maps edible diet entries to EAT inside LivingEntity; the ItemStack itself may return NONE.
    boolean eating =
        animation == UseAnim.EAT
            || animation == UseAnim.DRINK
            || (!DragonFoodHandler.dragonFoodHandlingIsDisabled()
                && DragonFoodHandler.isEdible(player, stack));
    return eating
        ? EntropyFoodService.profile(
            player, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())
        : null;
  }

  private static Vector3f colorForMeal(FoodProfile food) {
    return colorForTone(MealTone.forFood(food));
  }

  private static Vector3f colorForTone(MealTone tone) {
    return switch (tone) {
      case ORDER -> new Vector3f(0.52F, 0.90F, 1.0F);
      case CHAOS -> new Vector3f(0.65F, 0.34F, 0.94F);
      case PROTECTION -> new Vector3f(0.96F, 0.77F, 0.35F);
      case MANA -> new Vector3f(0.35F, 0.60F, 1.0F);
    };
  }

  private static Vector3f colorForEntropy(Player player, double entropy) {
    double threshold = EntropyVisualStateService.coreThreshold(player);
    Vector3f middle = new Vector3f(0.23F, 0.53F, 0.96F);
    return entropy <= threshold
        ? new Vector3f(0.67F, 0.93F, 1.0F)
            .lerp(middle, (float) Math.clamp(entropy / threshold, 0.0, 1.0))
        : middle.lerp(
            new Vector3f(0.61F, 0.29F, 0.86F),
            (float) Math.clamp((entropy - threshold) / (20.0 - threshold), 0.0, 1.0));
  }

  private static double pressure(Player player, Player observer) {
    if (player == observer) {
      EntropyExperienceView view =
          player.getExistingDataOrNull(EIDAttachments.ENTROPY_EXPERIENCE_VIEW);
      return view == null ? 0.0 : view.corePressure();
    }
    var strain = player.getEffect(EIDEffects.CORE_STRAIN_EFFECT);
    return strain == null ? 0.0 : Math.clamp((strain.getAmplifier() + 1) / 3.0, 0.0, 1.0);
  }

  private static Vec3 bone(Map<String, Vec3> bones, Player player, String... names) {
    if (bones == null) {
      return null;
    }
    double range = Math.max(3.0, player.getBbWidth() * 3.0 + player.getBbHeight());
    for (String name : names) {
      for (Map.Entry<String, Vec3> entry : bones.entrySet()) {
        String key = entry.getKey().toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
        Vec3 point = entry.getValue();
        if (name.equals(key)
            && point != null
            && Double.isFinite(point.x)
            && Double.isFinite(point.y)
            && Double.isFinite(point.z)
            && point.distanceToSqr(player.position()) <= range * range) {
          return point;
        }
      }
    }
    return null;
  }

  private static Vec3 anchor(Vec3 bone, Vec3 fallback, Player player, Feedback feedback, long now) {
    return bone != null && now >= feedback.boneTick && now - feedback.boneTick <= 2
        ? bone.add(player.position().subtract(feedback.boneOrigin))
        : fallback;
  }

  private static void particle(
      ClientLevel level, Vector3f color, Vec3 point, Vec3 motion, float size) {
    level.addParticle(
        new DustParticleOptions(color, size),
        point.x,
        point.y,
        point.z,
        motion.x,
        motion.y,
        motion.z);
  }

  private static boolean isVisible(Player player, Minecraft minecraft) {
    Player observer = minecraft.player;
    return observer != null
        && player.level() == minecraft.level
        && player.isAlive()
        && !player.isRemoved()
        && !player.isSpectator()
        && !player.isInvisibleTo(observer)
        && !player.hasEffect(EIDEffects.EXILE_EFFECT)
        && player.distanceToSqr(observer) <= MAX_DISTANCE_SQUARED
        && !(player == observer && minecraft.options.getCameraType().isFirstPerson())
        && PlayerUtil.playerIsEntropyIceDragon(player);
  }

  private static Feedback feedback(Player player) {
    Feedback state = FEEDBACK.get(player.getUUID());
    if (state == null || state.player != player) {
      state = new Feedback(player);
      FEEDBACK.put(player.getUUID(), state);
    }
    return state;
  }

  private static void enterWorld(ClientLevel level) {
    if (trackedLevel != level) {
      FEEDBACK.clear();
      trackedLevel = level;
    }
  }

  private static final class Feedback {
    private final Player player;
    private double entropy;
    private double pressure;
    private long mealEnd;
    private Vector3f mealColor = new Vector3f(0.52F, 0.90F, 1.0F);
    private long boneTick = Long.MIN_VALUE;
    private Vec3 boneOrigin = Vec3.ZERO;
    private Vec3 chest;
    private Vec3 leftWing;
    private Vec3 rightWing;
    private Vec3 tail;

    private Feedback(Player player) {
      this.player = player;
      this.entropy = EntropyAttachmentHandler.getEntropy(player);
    }
  }
}
