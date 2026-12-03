package com.craisinlord.integratedinventorypets.neoforge.event;

import com.craisinlord.integratedinventorypets.content.pet.IntegratedPetItem;
import com.craisinlord.integratedinventorypets.neoforge.registry.IntegratedInventoryPetsNeoforgeItems;
import com.inventorypets.InventoryPets;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class DungeonChestPets {
    private static final int MARKER_SLOT = 4;
    private static final List<String> DUNGEONS = List.of("Sky Dungeon", "Space Dungeon", "Sea Cave", "Tree Top", "Underground Dungeon", "Nether Dungeon");
    private static final List<Supplier<? extends Item>> FARM_POOL = List.of(InventoryPets.PET_SHEEP, InventoryPets.PET_COW, InventoryPets.PET_CHICKEN,
        InventoryPets.PET_PIG, InventoryPets.PET_SQUID, InventoryPets.PET_OCELOT, InventoryPets.PET_MOOSHROOM);
    private static final List<Supplier<? extends Item>> STREAMER_POOL = List.of(InventoryPets.PET_JUGGERNAUT, InventoryPets.PET_ILLUMINATI,
        InventoryPets.PET_SIAMESE, InventoryPets.PET_DIRT, InventoryPets.PET_COBBLESTONE);

    private static ServerLevel pendingLevel;
    private static BlockPos pendingPos;

    private DungeonChestPets() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.HIGHEST, PlayerInteractEvent.RightClickBlock.class, DungeonChestPets::beforeFill);
        bus.addListener(EventPriority.LOWEST, true, PlayerInteractEvent.RightClickBlock.class, DungeonChestPets::afterFill);
    }

    private static void beforeFill(PlayerInteractEvent.RightClickBlock event) {
        pendingLevel = null;
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(level.getBlockEntity(event.getPos()) instanceof ChestBlockEntity chest) || !chest.hasCustomName()) {
            return;
        }
        String name = chest.getCustomName().getString();
        if (DUNGEONS.stream().noneMatch(name::contains) || !chest.getItem(MARKER_SLOT).is(Items.POISONOUS_POTATO)) {
            return;
        }
        pendingLevel = level;
        pendingPos = event.getPos().immutable();
    }

    private static void afterFill(PlayerInteractEvent.RightClickBlock event) {
        if (pendingLevel == null || event.getLevel() != pendingLevel || !event.getPos().equals(pendingPos)) {
            return;
        }
        ServerLevel level = pendingLevel;
        pendingLevel = null;
        if (!(level.getBlockEntity(event.getPos()) instanceof ChestBlockEntity chest) || chest.getItem(MARKER_SLOT).is(Items.POISONOUS_POTATO)) {
            return;
        }
        RandomSource random = level.getRandom();
        joinPool(chest, FARM_POOL, IntegratedInventoryPetsNeoforgeItems.PET_APPLE_COW.get(), random);
        joinPool(chest, STREAMER_POOL, IntegratedInventoryPetsNeoforgeItems.PET_FAIRIE.get(), random);
    }

    private static void joinPool(ChestBlockEntity chest, List<Supplier<? extends Item>> pool, IntegratedPetItem pet, RandomSource random) {
        if (!pet.isAvailable()) {
            return;
        }
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (pool.stream().anyMatch(item -> stack.is(item.get())) && random.nextInt(pool.size() + 1) == 0) {
                chest.setItem(slot, new ItemStack(pet));
                chest.setChanged();
            }
        }
    }
}
