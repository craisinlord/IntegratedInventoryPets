package com.craisinlord.integratedinventorypets.neoforge.compat.gigeresque;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import java.util.UUID;
import mods.cybercat.gigeresque.common.entity.impl.classic.ChestbursterEntity;
import mods.cybercat.gigeresque.common.entity.impl.classic.FacehuggerEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GigeresqueEntities {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, IntegratedInventoryPets.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<PetFacehugger>> FACEHUGGER = ENTITIES.register("pet_facehugger",
        () -> EntityType.Builder.<PetFacehugger>of(PetFacehugger::new, MobCategory.MISC).sized(0.95F, 0.3F).clientTrackingRange(8)
            .build("pet_facehugger"));
    public static final DeferredHolder<EntityType<?>, EntityType<PetChestburster>> CHESTBURSTER = ENTITIES.register("pet_chestburster",
        () -> EntityType.Builder.<PetChestburster>of(PetChestburster::new, MobCategory.MISC).sized(0.5F, 0.25F).clientTrackingRange(8)
            .build("pet_chestburster"));

    private GigeresqueEntities() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener(EntityAttributeCreationEvent.class, event -> {
            event.put(FACEHUGGER.get(), FacehuggerEntity.createAttributes().build());
            event.put(CHESTBURSTER.get(), ChestbursterEntity.createAttributes().build());
        });
    }

    public static UUID facehugger(ServerLevel level, ServerPlayer owner, LivingEntity target) {
        PetFacehugger hugger = FACEHUGGER.get().create(level);
        if (hugger == null) {
            return null;
        }
        Vec3 look = owner.getLookAngle().multiply(1.0, 0.0, 1.0);
        Vec3 at = owner.position().add(look.lengthSqr() < 1.0E-4 ? Vec3.ZERO : look.normalize());
        hugger.moveTo(at.x, owner.getY(), at.z, owner.getYRot(), 0.0F);
        hugger.hunt(target);
        level.addFreshEntity(hugger);
        return hugger.getUUID();
    }

    public static boolean latched(Entity hugger, LivingEntity target) {
        return hugger instanceof PetFacehugger && hugger.getVehicle() == target;
    }

    public static void chestburster(ServerLevel level, Vec3 at, ServerPlayer owner, ParticleOptions blood) {
        PetChestburster burster = CHESTBURSTER.get().create(level);
        if (burster == null) {
            return;
        }
        burster.moveTo(at.x, at.y, at.z, owner.getYRot(), 0.0F);
        burster.serve(owner, blood);
        level.addFreshEntity(burster);
        burster.setDeltaMovement(0.0, 0.35, 0.0);
    }

    public static boolean isPetAlien(Entity entity) {
        return entity instanceof PetFacehugger || entity instanceof PetChestburster;
    }
}
