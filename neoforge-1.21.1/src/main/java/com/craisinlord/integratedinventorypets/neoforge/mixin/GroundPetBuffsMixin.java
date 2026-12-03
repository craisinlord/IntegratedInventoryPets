package com.craisinlord.integratedinventorypets.neoforge.mixin;

import com.craisinlord.integratedinventorypets.neoforge.IntegratedInventoryPetsConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = {"com.inventorypets.pets.petDirt", "com.inventorypets.pets.petCobblestone"})
public abstract class GroundPetBuffsMixin {
    @WrapOperation(method = "inventoryTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"), require = 1)
    private boolean integratedInventoryPets$noGroundBuffs(Player player, MobEffectInstance effect, Operation<Boolean> original) {
        return IntegratedInventoryPetsConfig.reworks() ? false : original.call(player, effect);
    }
}
