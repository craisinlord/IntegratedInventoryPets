package com.craisinlord.integratedinventorypets.compat;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import java.util.function.Predicate;

public final class OptionalMods {
    public static final String INVENTORY_PETS = "inventorypets";
    public static final String ANTARCHY = "antarchy";
    public static final String APPLE_COWS = "apple_cows";
    public static final String LUCKY_BLOCK = "lucky";
    public static final String DIMENSIONAL_DOORS = "dimdoors";
    public static final String ALEXS_CAVES = "alexscaves";

    private static boolean antarchy;
    private static boolean appleCows;
    private static boolean luckyBlock;
    private static boolean dimensionalDoors;
    private static boolean alexsCaves;

    private OptionalMods() {}

    public static void init(Predicate<String> isModLoaded) {
        antarchy = isModLoaded.test(ANTARCHY);
        appleCows = isModLoaded.test(APPLE_COWS);
        luckyBlock = isModLoaded.test(LUCKY_BLOCK);
        dimensionalDoors = isModLoaded.test(DIMENSIONAL_DOORS);
        alexsCaves = isModLoaded.test(ALEXS_CAVES);
        IntegratedInventoryPets.LOGGER.info("Apple Cow pet {} (antarchy={}, apple_cows={}), lucky={}, dimdoors={}, alexscaves={}",
            isAppleCowPetAvailable() ? "enabled" : "disabled", antarchy, appleCows, luckyBlock, dimensionalDoors, alexsCaves);
    }

    public static boolean isAppleCowPetAvailable() {
        return antarchy || appleCows;
    }

    public static boolean hasLuckyBlock() {
        return luckyBlock;
    }

    public static boolean hasDimensionalDoors() {
        return dimensionalDoors;
    }

    public static boolean hasAlexsCaves() {
        return alexsCaves;
    }
}
