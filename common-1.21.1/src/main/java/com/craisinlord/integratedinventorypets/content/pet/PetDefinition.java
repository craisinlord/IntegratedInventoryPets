package com.craisinlord.integratedinventorypets.content.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public record PetDefinition(TagKey<Item> foods, int hungryAtDamage, int feedCheckInterval) {
    public PetDefinition {
        if (hungryAtDamage < 1) {
            throw new IllegalArgumentException("A pet must allow at least one point of hunger damage");
        }
        if (feedCheckInterval < 1) {
            throw new IllegalArgumentException("Feed check interval must be positive");
        }
    }

    public static PetDefinition create(String foodTagPath) {
        return create(foodTagPath, 10, 40);
    }

    public static PetDefinition create(String foodTagPath, int hungryAtDamage, int feedCheckInterval) {
        return new PetDefinition(
            TagKey.create(Registries.ITEM, IntegratedInventoryPets.id(foodTagPath)),
            hungryAtDamage,
            feedCheckInterval
        );
    }

    public boolean isHungry(ItemStack stack) {
        return stack.getDamageValue() >= hungryAtDamage;
    }

    public ResourceLocation foodTagId() {
        return foods.location();
    }
}
