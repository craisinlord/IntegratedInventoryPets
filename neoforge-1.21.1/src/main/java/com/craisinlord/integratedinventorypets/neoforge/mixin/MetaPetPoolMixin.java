package com.craisinlord.integratedinventorypets.neoforge.mixin;

import com.craisinlord.integratedinventorypets.neoforge.pet.MetaPetPools;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets = {
    "com.inventorypets.pets.petMeta",
    "com.inventorypets.pets.petMeta25",
    "com.inventorypets.pets.petMeta50",
    "com.inventorypets.pets.petMeta75",
    "com.inventorypets.pets.petMeta100",
    "com.inventorypets.pets.petMetaAOE",
    "com.inventorypets.pets.petMetaFan",
    "com.inventorypets.pets.petMetaMob",
    "com.inventorypets.pets.petMetaPeaceful",
    "com.inventorypets.pets.petMetaSpecial",
    "com.inventorypets.pets.petMetaUtility",
    "com.inventorypets.pets.petMetaYouTuber"
}, remap = false)
public abstract class MetaPetPoolMixin {
    @Shadow(remap = false)
    private int basePet;

    @ModifyConstant(method = "use", remap = false, constant = @Constant(intValue = 66))
    private int integratedInventoryPets$roomForLastLegendary(int size) {
        return size + 1;
    }

    @WrapOperation(method = "use", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/item/ItemStack;copy()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack integratedInventoryPets$widenPool(ItemStack picked, Operation<ItemStack> original) {
        return MetaPetPools.pick(this.basePet, picked == null ? null : original.call(picked));
    }
}
