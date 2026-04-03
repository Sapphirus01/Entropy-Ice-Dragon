package by.sapphirus.entropy_ice_dragon.mixin;

import by.sapphirus.entropy_ice_dragon.entity.custom.OrbitingEntropyIceScaleItemDisplayEntity;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerEntity.class)
public class ServerEntityMixin {

    @Shadow private Entity entity;

    @Inject(method = "sendChanges", at = @At("HEAD"), cancellable = true)
    private void preventOrbitingEntitySync(CallbackInfo ci) {
        if (entity instanceof OrbitingEntropyIceScaleItemDisplayEntity) {
            ci.cancel();
        }
    }
}