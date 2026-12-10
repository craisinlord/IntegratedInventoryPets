package com.craisinlord.integratedinventorypets.neoforge.pet;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class ModAssets {
    private ModAssets() {
    }

    public static ResourceLocation id(String namespace, String name) {
        return ResourceLocation.fromNamespaceAndPath(namespace, name);
    }

    public static Holder<MobEffect> effect(String namespace, String name) {
        return BuiltInRegistries.MOB_EFFECT.getHolder(id(namespace, name)).<Holder<MobEffect>>map(holder -> holder).orElse(null);
    }

    public static SoundEvent sound(String namespace, String name, SoundEvent fallback) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(id(namespace, name));
        return event != null ? event : fallback;
    }

    public static ParticleOptions particle(String namespace, String name, ParticleOptions fallback) {
        return BuiltInRegistries.PARTICLE_TYPE.get(id(namespace, name)) instanceof ParticleOptions options ? options : fallback;
    }

    public static Optional<EntityType<?>> entity(String namespace, String name) {
        ResourceLocation key = id(namespace, name);
        return BuiltInRegistries.ENTITY_TYPE.containsKey(key) ? Optional.of(BuiltInRegistries.ENTITY_TYPE.get(key)) : Optional.empty();
    }

    public static DamageSource damage(ServerLevel level, String namespace, String name, Entity direct, Entity cause, DamageSource fallback) {
        ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, id(namespace, name));
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(key)
            .map(type -> new DamageSource(type, direct, cause))
            .orElse(fallback);
    }
}
