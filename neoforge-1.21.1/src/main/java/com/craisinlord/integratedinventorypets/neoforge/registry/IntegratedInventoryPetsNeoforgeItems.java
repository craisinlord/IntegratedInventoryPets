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
import com.craisinlord.integratedinventorypets.neoforge.pet.TremorsaurusPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.DeepOnePetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.MusselPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.DarknessPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.VesperPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.RainbowAntPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.RaycatPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.CaramelCubePetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.TremorzillaPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.NightmarePetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.LuxtructosaurusPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.AlienPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.EasterBunnyPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.WaystonePetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.TornadoPetItem;
import com.craisinlord.integratedinventorypets.neoforge.pet.GregPetItem;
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
    public static final DeferredItem<TremorsaurusPetItem> PET_TREMORSAURUS = ITEMS.registerItem(
        "pet_tremorsaurus", properties -> new TremorsaurusPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<DeepOnePetItem> PET_DEEP_ONE = ITEMS.registerItem(
        "pet_deep_one", properties -> new DeepOnePetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<MusselPetItem> PET_MUSSEL = ITEMS.registerItem(
        "pet_mussel", properties -> new MusselPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<DarknessPetItem> PET_DARKNESS = ITEMS.registerItem(
        "pet_darkness", properties -> new DarknessPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<VesperPetItem> PET_VESPER = ITEMS.registerItem(
        "pet_vesper", properties -> new VesperPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<RainbowAntPetItem> PET_RAINBOW_ANT = ITEMS.registerItem(
        "pet_rainbow_ant", properties -> new RainbowAntPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<RaycatPetItem> PET_RAYCAT = ITEMS.registerItem(
        "pet_raycat", properties -> new RaycatPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<CaramelCubePetItem> PET_CARAMEL_CUBE = ITEMS.registerItem(
        "pet_caramel_cube", properties -> new CaramelCubePetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<TremorzillaPetItem> PET_TREMORZILLA = ITEMS.registerItem(
        "pet_tremorzilla", properties -> new TremorzillaPetItem(properties.setNoRepair().rarity(Rarity.EPIC), FOOD_SOURCE));
    public static final DeferredItem<NightmarePetItem> PET_NIGHTMARE = ITEMS.registerItem(
        "pet_nightmare", properties -> new NightmarePetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<LuxtructosaurusPetItem> PET_LUXTRUCTOSAURUS = ITEMS.registerItem(
        "pet_luxtructosaurus", properties -> new LuxtructosaurusPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<AlienPetItem> PET_ALIEN = ITEMS.registerItem(
        "pet_alien", properties -> new AlienPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<EasterBunnyPetItem> PET_EASTER_BUNNY = ITEMS.registerItem(
        "pet_easter_bunny", properties -> new EasterBunnyPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<WaystonePetItem> PET_WAYSTONE = ITEMS.registerItem(
        "pet_waystone", properties -> new WaystonePetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<TornadoPetItem> PET_TORNADO = ITEMS.registerItem(
        "pet_tornado", properties -> new TornadoPetItem(properties.setNoRepair(), FOOD_SOURCE));
    public static final DeferredItem<GregPetItem> PET_GREG = ITEMS.registerItem(
        "pet_greg", properties -> new GregPetItem(properties.setNoRepair().rarity(Rarity.EPIC), FOOD_SOURCE));
    public static final DeferredItem<Item> GREG_WRENCH = ITEMS.registerSimpleItem("greg_wrench");
    public static final DeferredItem<Item> STAR_LEAF = ITEMS.registerSimpleItem("star_leaf");
}
