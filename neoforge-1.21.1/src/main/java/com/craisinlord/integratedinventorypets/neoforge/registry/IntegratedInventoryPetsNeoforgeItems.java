package com.craisinlord.integratedinventorypets.neoforge.registry;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.content.pet.AppleCowPetItem;
import com.craisinlord.integratedinventorypets.content.pet.FairiePetItem;
import com.craisinlord.integratedinventorypets.neoforge.integration.InventoryPetsFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.pet.DimensionalDoorPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.LeafyPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.LuckyBlockPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.MagnetPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.MonolithPetItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class IntegratedInventoryPetsNeoforgeItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(IntegratedInventoryPets.MODID);
    private static final InventoryPetsFoodSource FOOD_SOURCE = new InventoryPetsFoodSource();

    public static final DeferredItem<AppleCowPetItem> PET_APPLE_COW = ITEMS.registerItem(
        "pet_apple_cow", properties -> new AppleCowPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<FairiePetItem> PET_FAIRIE = ITEMS.registerItem(
        "pet_fairie", properties -> new FairiePetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<LeafyPetItem> PET_LEAFY = ITEMS.registerItem(
        "pet_leafy", properties -> new LeafyPetItem(properties.setNoRepair().rarity(Rarity.EPIC), FOOD_SOURCE));
    public static final DeferredItem<MagnetPetItem> PET_MAGNET = ITEMS.registerItem(
        "pet_magnet", properties -> new MagnetPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<LuckyBlockPetItem> PET_LUCKY_BLOCK = ITEMS.registerItem(
        "pet_lucky_block", properties -> new LuckyBlockPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<MonolithPetItem> PET_MONOLITH = ITEMS.registerItem(
        "pet_monolith", properties -> new MonolithPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<DimensionalDoorPetItem> PET_DIMENSIONAL_DOOR = ITEMS.registerItem(
        "pet_dimensional_door", properties -> new DimensionalDoorPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<Item> STAR_LEAF = ITEMS.registerSimpleItem("star_leaf");
}
