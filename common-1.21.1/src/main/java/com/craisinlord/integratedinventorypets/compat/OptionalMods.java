package com.craisinlord.integratedinventorypets.compat;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import java.util.function.Predicate;

public final class OptionalMods {
    public static final String INVENTORY_PETS = "inventorypets";
    public static final String ANTARCHY = "antarchy";
    public static final String APPLE_COWS = "apple_cows";

    private static boolean antarchy;
    private static boolean appleCows;

    private OptionalMods() {}

    public static void init(Predicate<String> isModLoaded) {
        antarchy = isModLoaded.test(ANTARCHY);
        appleCows = isModLoaded.test(APPLE_COWS);
        IntegratedInventoryPets.LOGGER.info("Apple Cow pet {} (antarchy={}, apple_cows={})",
            isAppleCowPetAvailable() ? "enabled" : "disabled", antarchy, appleCows);
    }

    public static boolean isAppleCowPetAvailable() {
        return antarchy || appleCows;
    }
}
