package com.craisinlord.integratedinventorypets.neoforge.rework;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

final class CheatDeathBridge {
    private static final String COOLDOWN = "slime_save_cooldown";
    private static final long FALLBACK_COOLDOWN = 6000L;
    private static MethodHandle ready;
    private static MethodHandle use;
    private static boolean resolved;

    private CheatDeathBridge() {
    }

    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        if (!ModList.get().isLoaded("integrated_superheroes")) {
            return;
        }
        try {
            Class<?> type = Class.forName("com.craisinlord.integrated_superheroes.hero.CheatDeath");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            ready = lookup.findStatic(type, "ready", MethodType.methodType(boolean.class, ServerPlayer.class));
            use = lookup.findStatic(type, "use", MethodType.methodType(void.class, ServerPlayer.class));
        } catch (ReflectiveOperationException | LinkageError e) {
            ready = null;
            use = null;
        }
    }

    static boolean ready(ServerPlayer player) {
        resolve();
        if (ready != null) {
            try {
                return (boolean) ready.invokeExact(player);
            } catch (Throwable ignored) {
            }
        }
        return PetRules.ready(player, COOLDOWN);
    }

    static void use(ServerPlayer player) {
        resolve();
        if (use != null) {
            try {
                use.invokeExact(player);
                return;
            } catch (Throwable ignored) {
            }
        }
        PetRules.start(player, COOLDOWN, FALLBACK_COOLDOWN);
    }
}
