package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;

public final class CavesAssets {
    private CavesAssets() {
    }

    public static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(OptionalMods.ALEXS_CAVES, name);
    }

    public static Holder<MobEffect> effect(String name) {
        return BuiltInRegistries.MOB_EFFECT.getHolder(id(name)).<Holder<MobEffect>>map(holder -> holder).orElse(null);
    }

    public static SoundEvent sound(String name, SoundEvent fallback) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(id(name));
        return event != null ? event : fallback;
    }

    public static ParticleOptions particle(String name, ParticleOptions fallback) {
        return BuiltInRegistries.PARTICLE_TYPE.get(id(name)) instanceof ParticleOptions options ? options : fallback;
    }
}
