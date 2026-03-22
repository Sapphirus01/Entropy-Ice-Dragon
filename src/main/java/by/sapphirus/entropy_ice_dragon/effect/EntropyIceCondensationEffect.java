package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.item.EIDItems;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

public class EntropyIceCondensationEffect extends MobEffect {
    public EntropyIceCondensationEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public void onEffectStarted(@NotNull LivingEntity livingEntity, int amplifier) {
        // 消耗3层熵冰效果
        int entropyIceAmplifier = Objects.requireNonNull(livingEntity.getEffect(EIDEffects.ENTROPYICE_EFFECT)).getAmplifier();
        if (!livingEntity.hasEffect(EIDEffects.ENTROPYICE_EFFECT) ||
                entropyIceAmplifier < 2) {
            return;
        }
        int augmentedAmplifier = entropyIceAmplifier - 3;
        livingEntity.removeEffect(EIDEffects.ENTROPYICE_EFFECT);
        if (augmentedAmplifier >= 0) {
            livingEntity.addEffect(new MobEffectInstance(EIDEffects.ENTROPYICE_EFFECT, -1, augmentedAmplifier));
        }

        // 生成1d(技能等级 + 1)个熵冰锥
        int count = ThreadLocalRandom.current().nextInt(2 + amplifier) + 1;
        if (livingEntity instanceof Player player) {
            player.addItem(new ItemStack(EIDItems.ENTROPY_ICICLE.get(), count));
        }
    }
}
