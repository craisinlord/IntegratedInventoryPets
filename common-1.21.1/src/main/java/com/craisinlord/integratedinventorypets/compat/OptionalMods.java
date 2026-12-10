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
    public static final String INFINITY = "infinity";
    public static final String GIGERESQUE = "gigeresque";
    public static final String WAYSTONES = "waystones";
    public static final String WEATHER2 = "weather2";

    private static boolean antarchy;
    private static boolean appleCows;
    private static boolean luckyBlock;
    private static boolean dimensionalDoors;
    private static boolean alexsCaves;
    private static boolean infinity;
    private static boolean gigeresque;
    private static boolean waystones;
    private static boolean weather2;

    private OptionalMods() {}

    public static void init(Predicate<String> isModLoaded) {
        antarchy = isModLoaded.test(ANTARCHY);
        appleCows = isModLoaded.test(APPLE_COWS);
        luckyBlock = isModLoaded.test(LUCKY_BLOCK);
        dimensionalDoors = isModLoaded.test(DIMENSIONAL_DOORS);
        alexsCaves = isModLoaded.test(ALEXS_CAVES);
        infinity = isModLoaded.test(INFINITY);
        gigeresque = isModLoaded.test(GIGERESQUE);
        waystones = isModLoaded.test(WAYSTONES);
        weather2 = isModLoaded.test(WEATHER2);
        IntegratedInventoryPets.LOGGER.info("Apple Cow pet {} (antarchy={}, apple_cows={}), lucky={}, dimdoors={}, alexscaves={}, infinity={}",
            isAppleCowPetAvailable() ? "enabled" : "disabled", antarchy, appleCows, luckyBlock, dimensionalDoors, alexsCaves, infinity);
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

    public static boolean hasAntarchy() {
        return antarchy;
    }

    public static boolean hasAntarchyInfinity() {
        return antarchy && infinity;
    }

    public static boolean hasAlexsCaves() {
        return alexsCaves;
    }

    public static boolean hasGigeresque() {
        return gigeresque;
    }

    public static boolean hasWaystones() {
        return waystones;
    }

    public static boolean hasWeather2() {
        return weather2;
    }
}
