package com.craisinlord.integratedinventorypets.neoforge.mixin;

import com.inventorypets.InventoryPets;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.craisinlord.integratedinventorypets.neoforge.IntegratedInventoryPetsConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = {"com.inventorypets.events.DeathSaveHandler", "com.inventorypets.events.LifeSaveAttackHandler"})
public abstract class SlimeSaveMixin {
    @WrapOperation(method = "notifyAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
    private static Item integratedInventoryPets$hideSlime(ItemStack stack, Operation<Item> original) {
        Item item = original.call(stack);
        return IntegratedInventoryPetsConfig.reworks() && item == InventoryPets.PET_SLIME.get() ? Items.AIR : item;
    }
}
