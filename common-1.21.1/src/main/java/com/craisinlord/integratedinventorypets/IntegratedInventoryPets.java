package com.craisinlord.integratedinventorypets;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class IntegratedInventoryPets {
    public static final String MODID = "integrated_inventory_pets";
    public static final Logger LOGGER = LogManager.getLogger();

    public static void init(Predicate<String> isModLoaded) {
        OptionalMods.init(isModLoaded);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
