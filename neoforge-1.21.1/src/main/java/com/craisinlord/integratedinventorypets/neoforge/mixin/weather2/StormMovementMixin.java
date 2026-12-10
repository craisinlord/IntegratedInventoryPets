package com.craisinlord.integratedinventorypets.neoforge.mixin.weather2;

import com.craisinlord.integratedinventorypets.neoforge.pet.TornadoPetItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import weather2.weathersystem.storm.StormObject;

@Mixin(value = StormObject.class, remap = false)
public abstract class StormMovementMixin {
    @Inject(method = "tickMovement", at = @At("HEAD"), cancellable = true)
    private void integrated_inventory_pets$steer(CallbackInfo ci) {
        if (TornadoPetItem.steer(this)) {
            ci.cancel();
        }
    }
}
