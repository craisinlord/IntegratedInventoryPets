package com.craisinlord.integratedinventorypets.neoforge.compat;

import com.craisinlord.antarchy.compat.infinity.InfinityCompat;
import com.craisinlord.antarchy.compat.infinity.InfinityWarpResult;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.transit.AntTransit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

public final class AntarchyInfinityCompat {
    private AntarchyInfinityCompat() {
    }

    public static boolean ready() {
        return InfinityCompat.get().isAvailable();
    }

    public static ResourceLocation randomDimension(RandomSource random) {
        return InfinityCompat.get().getRandomDimensionId(random, AntarchySettings.rainbowAntInfinityEasterEggChance());
    }

    public static boolean busy(ServerPlayer player) {
        return AntTransit.isActive(player);
    }

    public static boolean warp(ServerPlayer player, ResourceLocation dimension, Runnable onFail) {
        if (AntTransit.startWarp(player, () -> request(player, dimension, onFail), "message.antarchy.rainbow_ant_failed_dimension_create")) {
            return true;
        }
        return request(player, dimension, onFail);
    }

    private static boolean request(ServerPlayer player, ResourceLocation dimension, Runnable onFail) {
        InfinityWarpResult result = InfinityCompat.get().requestWarp(player, dimension);
        if (result == InfinityWarpResult.REJECTED || result == InfinityWarpResult.FAILED_GENERATION) {
            onFail.run();
            return false;
        }
        return true;
    }
}
