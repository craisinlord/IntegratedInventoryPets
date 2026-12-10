package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.neoforge.registry.IntegratedInventoryPetsNeoforgeItems;
import com.inventorypets.InventoryPets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class MetaPetPools {
    private static final double PLAIN_LEGENDARY_CHANCE = 0.03;
    private static final int BASE_COMMON_POOL = 59;
    private static final int BASE_LEGENDARY_POOL = 7;

    private static final List<Supplier<? extends Item>> COMMON = List.of(
        IntegratedInventoryPetsNeoforgeItems.PET_ALIEN,
        IntegratedInventoryPetsNeoforgeItems.PET_APPLE_COW,
        IntegratedInventoryPetsNeoforgeItems.PET_CARAMEL_CUBE,
        IntegratedInventoryPetsNeoforgeItems.PET_DARKNESS,
        IntegratedInventoryPetsNeoforgeItems.PET_DEEP_ONE,
        IntegratedInventoryPetsNeoforgeItems.PET_DIMENSIONAL_DOOR,
        IntegratedInventoryPetsNeoforgeItems.PET_FAIRIE,
        IntegratedInventoryPetsNeoforgeItems.PET_LUCKY_BLOCK,
        IntegratedInventoryPetsNeoforgeItems.PET_LUXTRUCTOSAURUS,
        IntegratedInventoryPetsNeoforgeItems.PET_MAGNET,
        IntegratedInventoryPetsNeoforgeItems.PET_MONOLITH,
        IntegratedInventoryPetsNeoforgeItems.PET_MUSSEL,
        IntegratedInventoryPetsNeoforgeItems.PET_NIGHTMARE,
        IntegratedInventoryPetsNeoforgeItems.PET_RAYCAT,
        IntegratedInventoryPetsNeoforgeItems.PET_TORNADO,
        IntegratedInventoryPetsNeoforgeItems.PET_TREMORSAURUS,
        IntegratedInventoryPetsNeoforgeItems.PET_VESPER,
        IntegratedInventoryPetsNeoforgeItems.PET_WAYSTONE);

    private static final List<Supplier<? extends Item>> LEGENDARY = List.of(
        IntegratedInventoryPetsNeoforgeItems.PET_LEAFY,
        IntegratedInventoryPetsNeoforgeItems.PET_TREMORZILLA,
        IntegratedInventoryPetsNeoforgeItems.PET_GREG);

    private static final List<Supplier<? extends Item>> PLAIN_JACKPOT = List.of(
        IntegratedInventoryPetsNeoforgeItems.PET_LEAFY,
        IntegratedInventoryPetsNeoforgeItems.PET_TREMORZILLA,
        IntegratedInventoryPetsNeoforgeItems.PET_GREG,
        InventoryPets.PET_CLOUD);

    private static final List<Supplier<? extends Item>> BASE_LEGENDARY = List.of(
        InventoryPets.PET_BLACK_HOLE,
        InventoryPets.PET_CLOUD,
        InventoryPets.PET_PUFFERFISH,
        InventoryPets.PET_SLIME,
        InventoryPets.PET_SUN,
        InventoryPets.PET_WITHER);

    private static final List<Supplier<? extends Item>> SPECIAL = List.of(
        IntegratedInventoryPetsNeoforgeItems.PET_ALIEN,
        IntegratedInventoryPetsNeoforgeItems.PET_APPLE_COW,
        IntegratedInventoryPetsNeoforgeItems.PET_CARAMEL_CUBE,
        IntegratedInventoryPetsNeoforgeItems.PET_DARKNESS,
        IntegratedInventoryPetsNeoforgeItems.PET_DEEP_ONE,
        IntegratedInventoryPetsNeoforgeItems.PET_DIMENSIONAL_DOOR,
        IntegratedInventoryPetsNeoforgeItems.PET_FAIRIE,
        IntegratedInventoryPetsNeoforgeItems.PET_LEAFY,
        IntegratedInventoryPetsNeoforgeItems.PET_LUCKY_BLOCK,
        IntegratedInventoryPetsNeoforgeItems.PET_LUXTRUCTOSAURUS,
        IntegratedInventoryPetsNeoforgeItems.PET_MAGNET,
        IntegratedInventoryPetsNeoforgeItems.PET_MONOLITH,
        IntegratedInventoryPetsNeoforgeItems.PET_MUSSEL,
        IntegratedInventoryPetsNeoforgeItems.PET_NIGHTMARE,
        IntegratedInventoryPetsNeoforgeItems.PET_RAYCAT,
        IntegratedInventoryPetsNeoforgeItems.PET_TORNADO,
        IntegratedInventoryPetsNeoforgeItems.PET_TREMORSAURUS,
        IntegratedInventoryPetsNeoforgeItems.PET_TREMORZILLA,
        IntegratedInventoryPetsNeoforgeItems.PET_VESPER,
        IntegratedInventoryPetsNeoforgeItems.PET_WAYSTONE,
        IntegratedInventoryPetsNeoforgeItems.PET_GREG);

    private static final List<Supplier<? extends Item>> AOE = List.of(
        IntegratedInventoryPetsNeoforgeItems.PET_TORNADO,
        IntegratedInventoryPetsNeoforgeItems.PET_LUXTRUCTOSAURUS);

    private static final List<Supplier<? extends Item>> FAN = List.of(
        IntegratedInventoryPetsNeoforgeItems.PET_APPLE_COW,
        IntegratedInventoryPetsNeoforgeItems.PET_RAYCAT,
        IntegratedInventoryPetsNeoforgeItems.PET_CARAMEL_CUBE);

    private static final List<Supplier<? extends Item>> MOB = List.of(
        IntegratedInventoryPetsNeoforgeItems.PET_TREMORSAURUS,
        IntegratedInventoryPetsNeoforgeItems.PET_DEEP_ONE,
        IntegratedInventoryPetsNeoforgeItems.PET_MUSSEL,
        IntegratedInventoryPetsNeoforgeItems.PET_RAYCAT,
        IntegratedInventoryPetsNeoforgeItems.PET_VESPER,
        IntegratedInventoryPetsNeoforgeItems.PET_CARAMEL_CUBE,
        IntegratedInventoryPetsNeoforgeItems.PET_NIGHTMARE,
        IntegratedInventoryPetsNeoforgeItems.PET_LUXTRUCTOSAURUS,
        IntegratedInventoryPetsNeoforgeItems.PET_ALIEN,
        IntegratedInventoryPetsNeoforgeItems.PET_APPLE_COW);

    private static final List<Supplier<? extends Item>> PEACEFUL = List.of(
        IntegratedInventoryPetsNeoforgeItems.PET_FAIRIE);

    private static final List<Supplier<? extends Item>> UTILITY = List.of(
        IntegratedInventoryPetsNeoforgeItems.PET_MAGNET,
        IntegratedInventoryPetsNeoforgeItems.PET_WAYSTONE,
        IntegratedInventoryPetsNeoforgeItems.PET_DIMENSIONAL_DOOR,
        IntegratedInventoryPetsNeoforgeItems.PET_MONOLITH,
        IntegratedInventoryPetsNeoforgeItems.PET_LUCKY_BLOCK,
        IntegratedInventoryPetsNeoforgeItems.PET_DARKNESS,
        IntegratedInventoryPetsNeoforgeItems.PET_TORNADO);

    private static final List<Supplier<? extends Item>> YOUTUBER = List.of(
        IntegratedInventoryPetsNeoforgeItems.PET_FAIRIE);

    private MetaPetPools() {
    }

    public static ItemStack pick(int basePet, ItemStack picked) {
        return switch (basePet) {
            case 0 -> plain(picked);
            case 20 -> category(picked, 3, AOE);
            case 30 -> category(picked, 8, FAN);
            case 40 -> category(picked, 8, MOB);
            case 50 -> category(picked, 7, PEACEFUL);
            case 60 -> category(picked, 12, SPECIAL);
            case 70 -> category(picked, 13, UTILITY);
            case 80 -> category(picked, 3, YOUTUBER);
            case 100, 101, 102, 103 -> legendaryOdds(picked);
            default -> picked == null ? roll(BASE_LEGENDARY) : picked;
        };
    }

    private static ItemStack plain(ItemStack picked) {
        if (ThreadLocalRandom.current().nextDouble() < PLAIN_LEGENDARY_CHANCE) {
            return roll(PLAIN_JACKPOT);
        }
        if (picked == null) {
            return roll(BASE_LEGENDARY);
        }
        if (isBaseLegendary(picked) || isMeta(picked)) {
            return picked;
        }
        return widen(picked, BASE_COMMON_POOL, COMMON);
    }

    private static ItemStack legendaryOdds(ItemStack picked) {
        if (picked == null) {
            List<Supplier<? extends Item>> pool = new ArrayList<>(BASE_LEGENDARY);
            pool.addAll(LEGENDARY);
            return roll(pool);
        }
        if (isBaseLegendary(picked)) {
            return widen(picked, BASE_LEGENDARY_POOL, LEGENDARY);
        }
        if (isMeta(picked)) {
            return picked;
        }
        return widen(picked, BASE_COMMON_POOL, COMMON);
    }

    private static ItemStack category(ItemStack picked, int baseSize, List<Supplier<? extends Item>> extras) {
        if (picked == null) {
            return roll(extras);
        }
        if (isMeta(picked)) {
            return picked;
        }
        return widen(picked, baseSize, extras);
    }

    private static ItemStack widen(ItemStack picked, int baseSize, List<Supplier<? extends Item>> extras) {
        List<Supplier<? extends Item>> available = available(extras);
        int index = ThreadLocalRandom.current().nextInt(baseSize + available.size());
        return index < baseSize ? picked : stack(available.get(index - baseSize));
    }

    private static ItemStack roll(List<Supplier<? extends Item>> pool) {
        List<Supplier<? extends Item>> available = available(pool);
        return stack(available.get(ThreadLocalRandom.current().nextInt(available.size())));
    }

    private static List<Supplier<? extends Item>> available(List<Supplier<? extends Item>> pool) {
        return pool.stream().filter(item -> !(item.get() instanceof GregPetItem greg) || greg.isAvailable()).toList();
    }

    private static ItemStack stack(Supplier<? extends Item> item) {
        return new ItemStack(item.get());
    }

    private static boolean isMeta(ItemStack stack) {
        return stack.is(InventoryPets.PET_META.get());
    }

    private static boolean isBaseLegendary(ItemStack stack) {
        if (stack.is(InventoryPets.PET_CHRISTMAS_TREE.get())) {
            return true;
        }
        for (Supplier<? extends Item> item : BASE_LEGENDARY) {
            if (stack.is(item.get())) {
                return true;
            }
        }
        return false;
    }
}
