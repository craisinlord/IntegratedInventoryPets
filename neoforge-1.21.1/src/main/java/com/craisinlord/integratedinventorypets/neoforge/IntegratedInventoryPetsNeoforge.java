package com.craisinlord.integratedinventorypets.neoforge;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.IntegratedPetItem;
import com.craisinlord.integratedinventorypets.neoforge.event.DungeonChestPets;
import com.craisinlord.integratedinventorypets.neoforge.pet.NewPetEvents;
import java.util.List;
import net.neoforged.neoforge.registries.DeferredItem;
import com.craisinlord.integratedinventorypets.neoforge.event.PetAbilityEvents;
import com.craisinlord.integratedinventorypets.neoforge.registry.IntegratedInventoryPetsNeoforgeItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetAbilities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(IntegratedInventoryPets.MODID)
public class IntegratedInventoryPetsNeoforge {
    private static final ResourceKey<CreativeModeTab> INVENTORY_PETS_TAB = ResourceKey.create(
        Registries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath(OptionalMods.INVENTORY_PETS, "inventorypets"));

    public IntegratedInventoryPetsNeoforge(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, IntegratedInventoryPetsConfig.SPEC);
        IntegratedInventoryPets.init(ModList.get()::isLoaded);
        IntegratedInventoryPetsNeoforgeItems.ITEMS.register(modBus);
        if (OptionalMods.hasGigeresque()) {
            com.craisinlord.integratedinventorypets.neoforge.compat.gigeresque.GigeresqueEntities.register(modBus);
        }
        modBus.addListener(IntegratedInventoryPetsNeoforge::onBuildCreativeTabs);
        PetAbilityEvents.register(NeoForge.EVENT_BUS);
        DungeonChestPets.register(NeoForge.EVENT_BUS);
        PetAbilities.register(modBus);
        NewPetEvents.register(NeoForge.EVENT_BUS);
        NewPetEvents.registerMod(modBus);
    }

    private static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(INVENTORY_PETS_TAB)) {
            return;
        }
        for (DeferredItem<? extends IntegratedPetItem> pet : List.of(
            IntegratedInventoryPetsNeoforgeItems.PET_FAIRIE, IntegratedInventoryPetsNeoforgeItems.PET_LEAFY, IntegratedInventoryPetsNeoforgeItems.PET_APPLE_COW,
            IntegratedInventoryPetsNeoforgeItems.PET_RAINBOW_ANT, IntegratedInventoryPetsNeoforgeItems.PET_NIGHTMARE,
            IntegratedInventoryPetsNeoforgeItems.PET_EASTER_BUNNY, IntegratedInventoryPetsNeoforgeItems.PET_MAGNET,
            IntegratedInventoryPetsNeoforgeItems.PET_TREMORSAURUS, IntegratedInventoryPetsNeoforgeItems.PET_TREMORZILLA, IntegratedInventoryPetsNeoforgeItems.PET_LUXTRUCTOSAURUS,
            IntegratedInventoryPetsNeoforgeItems.PET_DEEP_ONE, IntegratedInventoryPetsNeoforgeItems.PET_MUSSEL, IntegratedInventoryPetsNeoforgeItems.PET_RAYCAT,
            IntegratedInventoryPetsNeoforgeItems.PET_DARKNESS, IntegratedInventoryPetsNeoforgeItems.PET_VESPER, IntegratedInventoryPetsNeoforgeItems.PET_CARAMEL_CUBE,
            IntegratedInventoryPetsNeoforgeItems.PET_MONOLITH, IntegratedInventoryPetsNeoforgeItems.PET_DIMENSIONAL_DOOR, IntegratedInventoryPetsNeoforgeItems.PET_LUCKY_BLOCK,
            IntegratedInventoryPetsNeoforgeItems.PET_ALIEN, IntegratedInventoryPetsNeoforgeItems.PET_WAYSTONE, IntegratedInventoryPetsNeoforgeItems.PET_TORNADO,
            IntegratedInventoryPetsNeoforgeItems.PET_GREG)) {
            if (pet.get().isAvailable()) {
                event.accept(pet.get());
            }
        }
    }
}
