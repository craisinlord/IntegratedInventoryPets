package com.craisinlord.integratedinventorypets.neoforge.mixin;

import com.craisinlord.integratedinventorypets.neoforge.pet.SonarPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class SonarGlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void integratedInventoryPets$sonarGlow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (SonarPayload.glowing(entity.getId())) {
            cir.setReturnValue(true);
        }
    }
}
