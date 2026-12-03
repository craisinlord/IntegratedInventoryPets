package com.craisinlord.integratedinventorypets.neoforge.rework;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class UltimateWolf {
    private static final String MARK = "integrated_inventory_pets_ultimate_wolf";
    private static final ResourceLocation SWORD = ResourceLocation.fromNamespaceAndPath("antarchy", "ultimate_sword");

    private UltimateWolf() {
    }

    public static Item sword() {
        Item item = BuiltInRegistries.ITEM.get(SWORD);
        return item == Items.AIR ? Items.NETHERITE_SWORD : item;
    }

    public static void upgrade(Wolf wolf, Player owner, ItemStack pet) {
        wolf.getPersistentData().putBoolean(MARK, true);
        AttributeInstance scale = wolf.getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(1.4);
        AttributeInstance health = wolf.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(60.0);
        wolf.setHealth(60.0F);
        ItemStack blade = new ItemStack(sword());
        blade.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        wolf.setItemSlot(EquipmentSlot.MAINHAND, blade);
        wolf.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        if (pet == null || !pet.has(DataComponents.CUSTOM_NAME)) {
            wolf.setCustomName(Component.translatable("entity.integrated_inventory_pets.ultimate_wolf"));
        }
        damage(wolf, owner);
    }

    public static void scale(ServerPlayer owner) {
        for (Wolf wolf : owner.serverLevel().getEntitiesOfClass(Wolf.class, owner.getBoundingBox().inflate(32.0),
                wolf -> wolf.isAlive() && wolf.getPersistentData().getBoolean(MARK) && wolf.isOwnedBy(owner))) {
            damage(wolf, owner);
        }
    }

    private static void damage(Wolf wolf, Player owner) {
        AttributeInstance attack = wolf.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null || owner == null) return;
        double value = Math.max(4.0, owner.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6);
        if (Math.abs(attack.getBaseValue() - value) > 0.01) attack.setBaseValue(value);
    }
}
