package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.Entropy_ice_dragon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

public class ExileEffect extends MobEffect {

    // 注册
    public ExileEffect(MobEffectCategory category, int color) {
        super(category,color);
            // 攻击伤害
            this.addAttributeModifier(Attributes.ATTACK_DAMAGE,
                ResourceLocation.fromNamespaceAndPath(Entropy_ice_dragon.MODID, "exile"),-1f,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
        livingEntity.setInvisible(true);

        if (livingEntity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setDeltaMovement(Vec3.ZERO);
        }

        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void onEffectStarted(LivingEntity livingEntity, int amplifier) {
        // 设置观察者再调回来，用于消除仇恨
        //if (livingEntity instanceof ServerPlayer serverPlayer) {
        //    serverPlayer.setGameMode(GameType.SPECTATOR);
        //    serverPlayer.setGameMode(GameType.SURVIVAL);
        //}
    }

    // “放逐”效果结束
    public static void onEffectExpired(LivingEntity livingEntity, int amplifier) {
        livingEntity.setInvisible(false);

        if (livingEntity instanceof Mob mob) {
            mob.setNoAi(false);
        }
    }

}
