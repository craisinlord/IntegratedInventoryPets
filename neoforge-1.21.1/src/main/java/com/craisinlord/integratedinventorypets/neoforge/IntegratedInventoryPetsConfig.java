package com.craisinlord.integratedinventorypets.neoforge;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class IntegratedInventoryPetsConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue PET_REWORKS;
    public static final ModConfigSpec.BooleanValue GREG_PET_ENABLED;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        PET_REWORKS = builder
            .comment("Reworked abilities for Blaze, Ghast, Creeper, Squid, Pufferfish, Iron Golem, Magma Cube, Wolf, Ocelot, Cheetah, Slime and Snow Golem pets")
            .define("petReworks", true);
        GREG_PET_ENABLED = builder.define("gregPetEnabled", false);
        SPEC = builder.build();
    }

    private IntegratedInventoryPetsConfig() {
    }

    public static boolean reworks() {
        return SPEC.isLoaded() && PET_REWORKS.get();
    }

    public static boolean gregPetEnabled() {
        return SPEC.isLoaded() && GREG_PET_ENABLED.get();
    }
}
