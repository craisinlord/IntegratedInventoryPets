package com.craisinlord.integratedinventorypets.neoforge.mixin;

import com.craisinlord.integratedinventorypets.neoforge.rework.UltimateWolf;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.craisinlord.integratedinventorypets.neoforge.IntegratedInventoryPetsConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.inventorypets.pets.petWolf")
public abstract class WolfSummonMixin {
    @WrapOperation(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean integratedInventoryPets$ultimateWolf(Level level, Entity entity, Operation<Boolean> original,
                                             @Local(argsOnly = true) Player player, @Local(argsOnly = true) InteractionHand hand) {
        if (IntegratedInventoryPetsConfig.reworks() && entity instanceof Wolf wolf) UltimateWolf.upgrade(wolf, player, player.getItemInHand(hand));
        return original.call(level, entity);
    }
}
