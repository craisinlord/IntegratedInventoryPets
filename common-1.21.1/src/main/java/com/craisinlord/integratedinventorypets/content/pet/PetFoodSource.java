package com.craisinlord.integratedinventorypets.content.pet;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public interface PetFoodSource {
    boolean consumeFood(Player player, ItemStack petStack, TagKey<Item> foods);
}
