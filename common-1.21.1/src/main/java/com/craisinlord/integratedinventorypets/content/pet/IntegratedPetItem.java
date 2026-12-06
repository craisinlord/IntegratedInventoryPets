package com.craisinlord.integratedinventorypets.content.pet;

import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public abstract class IntegratedPetItem extends Item {
    private final PetDefinition definition;
    private final PetFoodSource foodSource;

    protected IntegratedPetItem(Properties properties, PetDefinition definition, PetFoodSource foodSource) {
        super(properties.stacksTo(1).durability(definition.hungryAtDamage() + 1));
        this.definition = definition;
        this.foodSource = foodSource;
    }

    public boolean isAvailable() {
        return true;
    }

    public final boolean isHungry(ItemStack stack) {
        return definition.isHungry(stack);
    }

    public final boolean isActive(ItemStack stack, int slot) {
        return Inventory.isHotbarSlot(slot) && !isHungry(stack);
    }

    protected final void consumeEnergy(ItemStack stack, Player player) {
        consumeEnergy(stack, player, 1);
    }

    protected final void consumeEnergy(ItemStack stack, Player player, int amount) {
        if (amount > 0 && !player.isCreative() && !isHungry(stack)) {
            stack.setDamageValue(Math.min(definition.hungryAtDamage(), stack.getDamageValue() + amount));
        }
    }

    public boolean hasActivePet(Player player) {
        return !activePet(player).isEmpty();
    }

    public ItemStack activePet(Player player) {
        if (!isAvailable()) {
            return ItemStack.EMPTY;
        }
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(this) && (player.isCreative() || isActive(stack, slot))) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public void spendEnergy(Player player, int amount) {
        ItemStack stack = activePet(player);
        if (!stack.isEmpty()) {
            consumeEnergy(stack, player, amount);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player) || !isAvailable()) {
            return;
        }
        if (!Inventory.isHotbarSlot(slot)) {
            return;
        }

        if (isHungry(stack)) {
            if (player.isCreative()) {
                onActiveTick(stack, serverLevel, player);
            } else if (serverLevel.getGameTime() % definition.feedCheckInterval() == 0
                && foodSource.consumeFood(player, stack, definition.foods())) {
                stack.setDamageValue(0);
            }
            return;
        }

        onActiveTick(stack, serverLevel, player);
    }

    protected void onActiveTick(ItemStack stack, ServerLevel level, Player player) {
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = "tooltip." + BuiltInRegistries.ITEM.getKey(this).toLanguageKey();
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GREEN));
        String foods = BuiltInRegistries.ITEM.getTag(definition.foods())
            .map(set -> set.stream().map(holder -> holder.value().getDescription().getString()).collect(Collectors.joining(", ")))
            .filter(text -> !text.isEmpty())
            .orElse(definition.foodTagId().toString());
        tooltip.add(Component.translatable("tooltip.integrated_inventory_pets.food_tag", foods).withStyle(ChatFormatting.GRAY));
        if (!isAvailable()) {
            tooltip.add(Component.translatable(disabledKey()).withStyle(ChatFormatting.DARK_RED));
        }
    }

    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled";
    }
}
