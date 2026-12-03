package com.craisinlord.integratedinventorypets.neoforge.integration;

import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.inventorypets.InventoryPets;
import com.inventorypets.inventory.ChestData;
import com.inventorypets.items.feedBag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

public final class InventoryPetsFoodSource implements PetFoodSource {
    @Override
    public boolean consumeFood(Player player, ItemStack petStack, TagKey<Item> foods) {
        for (ItemStack candidate : player.getInventory().items) {
            if (candidate != petStack && candidate.is(foods)) {
                candidate.shrink(1);
                return true;
            }
        }
        for (ItemStack candidate : player.getInventory().offhand) {
            if (candidate != petStack && candidate.is(foods)) {
                candidate.shrink(1);
                return true;
            }
        }
        for (ItemStack bagStack : player.getInventory().items) {
            if (consumeFromBag(bagStack, foods)) {
                return true;
            }
        }
        for (ItemStack bagStack : player.getInventory().offhand) {
            if (consumeFromBag(bagStack, foods)) {
                return true;
            }
        }
        return false;
    }

    private boolean consumeFromBag(ItemStack bagStack, TagKey<Item> foods) {
        if (!bagStack.is(InventoryPets.FEED_BAG.get())) {
            return false;
        }
        ChestData data = feedBag.getData(bagStack);
        if (data == null) {
            return false;
        }
        IItemHandler handler = data.getOptional().orElse(null);
        if (handler == null) {
            return false;
        }
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (handler.getStackInSlot(slot).is(foods) && !handler.extractItem(slot, 1, false).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
