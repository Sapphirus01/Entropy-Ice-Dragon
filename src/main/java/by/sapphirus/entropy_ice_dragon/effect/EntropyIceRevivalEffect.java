package by.sapphirus.entropy_ice_dragon.effect;

import by.sapphirus.entropy_ice_dragon.attachment.EIDAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class EntropyIceRevivalEffect extends MobEffect {
    public EntropyIceRevivalEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    // 当shouldApplyEffectTickThisTick()返回true时，applyEffectTick()才会被调用
    @Override
    public boolean applyEffectTick(@NotNull LivingEntity livingEntity, int amplifier) {
        if (livingEntity instanceof Player player && player.getData(EIDAttachments.ENTROPY_ICE_REVIVAL_TIMER) > 0) {
            player.setData(EIDAttachments.ENTROPY_ICE_REVIVAL_TIMER, player.getData(EIDAttachments.ENTROPY_ICE_REVIVAL_TIMER) - 20);
            player.sendSystemMessage(Component.literal(String.valueOf(player.getData(EIDAttachments.ENTROPY_ICE_REVIVAL_TIMER))));
        }

        return true;
    }
    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }
}
