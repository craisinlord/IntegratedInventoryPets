package com.craisinlord.integratedinventorypets.neoforge.rework;

import com.inventorypets.InventoryPets;
import com.inventorypets.config.InventoryPetsConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.Tags;

public final class PetRules {
    private static final String COOLDOWNS = "integrated_inventory_pets_pet_cooldowns";
    private static final Map<UUID, PetState> STATES = new HashMap<>();

    private PetRules() {
    }

    public enum Pet {
        BLAZE(InventoryPets.PET_BLAZE::get, InventoryPetsConfig.disableBlaze, 1),
        GHAST(InventoryPets.PET_GHAST::get, InventoryPetsConfig.disableGhast, 3),
        CREEPER(InventoryPets.PET_CREEPER::get, InventoryPetsConfig.disableCreeper, 3),
        SQUID(InventoryPets.PET_SQUID::get, InventoryPetsConfig.disableSquid, 1),
        PUFFERFISH(InventoryPets.PET_PUFFERFISH::get, InventoryPetsConfig.disablePufferfish, 1),
        IRON_GOLEM(InventoryPets.PET_IRON_GOLEM::get, InventoryPetsConfig.disableIronGolem, 1),
        MAGMA_CUBE(InventoryPets.PET_MAGMA_CUBE::get, InventoryPetsConfig.disableMagmaCube, 1),
        WOLF(InventoryPets.PET_WOLF::get, InventoryPetsConfig.disableWolf, 1),
        OCELOT(InventoryPets.PET_OCELOT::get, InventoryPetsConfig.disableOcelot, 1),
        CHEETAH(InventoryPets.PET_CHEETAH::get, InventoryPetsConfig.disableCheetah, 1),
        SLIME(InventoryPets.PET_SLIME::get, InventoryPetsConfig.disableSlime, 1),
        SNOW_GOLEM(InventoryPets.PET_SNOW_GOLEM::get, InventoryPetsConfig.disableSnowGolem, 1),
        DIRT(InventoryPets.PET_DIRT::get, InventoryPetsConfig.disableDirt, 1),
        COBBLESTONE(InventoryPets.PET_COBBLESTONE::get, InventoryPetsConfig.disableCobblestone, 1),
        PAC_MAN(InventoryPets.PET_PACMAN::get, InventoryPetsConfig.disablePacMan, 1),
        HEART(InventoryPets.PET_HEART::get, InventoryPetsConfig.disableHeart, 4),
        SHIELD(InventoryPets.PET_SHIELD::get, InventoryPetsConfig.disableShield, 4),
        MOON(InventoryPets.PET_MOON::get, InventoryPetsConfig.disableMoon, 3),
        BLACK_HOLE(InventoryPets.PET_BLACK_HOLE::get, InventoryPetsConfig.disableBlackHole, 3);

        private final Supplier<Item> item;
        private final ModConfigSpec.BooleanValue disabled;
        private final int hungerLimit;

        Pet(Supplier<Item> item, ModConfigSpec.BooleanValue disabled, int hungerLimit) {
            this.item = item;
            this.disabled = disabled;
            this.hungerLimit = hungerLimit;
        }

        public Item item() {
            return item.get();
        }

        public boolean is(ItemStack stack) {
            return !stack.isEmpty() && stack.is(item());
        }

        public boolean disabled() {
            return disabled.get();
        }

        public boolean awake(ItemStack stack) {
            return is(stack) && stack.getDamageValue() < hungerLimit;
        }

        public boolean active(Player player) {
            if (player == null || disabled.get()) return false;
            return stack(player) != null;
        }

        public ItemStack stack(Player player) {
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (awake(stack)) return stack;
            }
            return null;
        }

        public static Pet of(ItemStack stack) {
            for (Pet pet : values()) {
                if (pet.is(stack)) return pet;
            }
            return null;
        }
    }

    public static final class PetState {
        int sprintTicks;
        boolean pounced;
        int blazeCharges = -1;
        int blazeRecharge;
        int blazeFireDelay;
        int sentCharges = Integer.MIN_VALUE;
        boolean sentCharged;
    }

    public static PetState state(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new PetState());
    }

    public static void forget(Player player) {
        STATES.remove(player.getUUID());
    }

    public static void clear() {
        STATES.clear();
    }

    public static boolean isBoss(Entity entity) {
        return entity.getType().is(Tags.EntityTypes.BOSSES);
    }

    public static long now(Entity entity) {
        return entity.level().getGameTime();
    }

    public static long remaining(Entity entity, String key) {
        CompoundTag tag = entity.getPersistentData().getCompound(COOLDOWNS);
        return Math.max(0L, tag.getLong(key) - now(entity));
    }

    public static boolean ready(Entity entity, String key) {
        return remaining(entity, key) <= 0L;
    }

    public static void start(Entity entity, String key, long ticks) {
        CompoundTag data = entity.getPersistentData();
        CompoundTag tag = data.getCompound(COOLDOWNS);
        tag.putLong(key, now(entity) + ticks);
        data.put(COOLDOWNS, tag);
    }

    public static void clearTimer(Entity entity, String key) {
        CompoundTag data = entity.getPersistentData();
        CompoundTag tag = data.getCompound(COOLDOWNS);
        tag.remove(key);
        data.put(COOLDOWNS, tag);
    }

    public static boolean recharging(Player player, String key) {
        long left = remaining(player, key);
        if (left <= 0L) return false;
        player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.pet.recharging", (left + 19L) / 20L), true);
        return true;
    }

    public static void feedCost(Player player, ItemStack stack) {
        if (InventoryPetsConfig.petsMustEat.get() && !player.isCreative()) {
            stack.setDamageValue(stack.getDamageValue() + 1);
        }
    }
}
