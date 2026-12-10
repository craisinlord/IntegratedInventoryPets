package com.craisinlord.integratedinventorypets.neoforge.mixin.weather2;

import com.craisinlord.integratedinventorypets.neoforge.pet.TornadoPetItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import weather2.weathersystem.storm.StormObject;
import weather2.weathersystem.storm.TornadoHelper;

@Mixin(value = TornadoHelper.class, remap = false)
public abstract class TornadoGrabMixin {
    @Shadow
    public StormObject storm;

    @Inject(method = "canGrab", at = @At("HEAD"), cancellable = true)
    private void integrated_inventory_pets$keepFarms(Level level, BlockState state, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (TornadoPetItem.keepsBlock(storm, state)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canGrabEntity", at = @At("HEAD"), cancellable = true)
    private void integrated_inventory_pets$spare(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (TornadoPetItem.spared(storm, entity)) {
            cir.setReturnValue(false);
        }
    }
}
