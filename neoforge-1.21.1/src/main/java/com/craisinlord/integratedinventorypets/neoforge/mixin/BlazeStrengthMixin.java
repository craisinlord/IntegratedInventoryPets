package com.craisinlord.integratedinventorypets.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import com.craisinlord.integratedinventorypets.neoforge.IntegratedInventoryPetsConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.inventorypets.pets.petBlaze")
public abstract class BlazeStrengthMixin {
    @WrapOperation(method = "inventoryTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
    private boolean integratedInventoryPets$noStrength(Player player, MobEffectInstance effect, Operation<Boolean> original) {
        return IntegratedInventoryPetsConfig.reworks() ? false : original.call(player, effect);
    }
}
