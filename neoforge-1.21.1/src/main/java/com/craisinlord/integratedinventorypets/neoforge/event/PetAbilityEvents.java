package com.craisinlord.integratedinventorypets.neoforge.event;

import com.craisinlord.integratedinventorypets.content.pet.AppleShower;
import com.craisinlord.integratedinventorypets.content.pet.FairiePetItem;
import com.craisinlord.integratedinventorypets.neoforge.registry.IntegratedInventoryPetsNeoforgeItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class PetAbilityEvents {
    private PetAbilityEvents() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(PetAbilityEvents::onProjectileImpact);
        bus.addListener(PetAbilityEvents::onModdedProjectileHit);
        bus.addListener(PetAbilityEvents::onUseTick);
        bus.addListener(PetAbilityEvents::onPlayerTick);
        bus.addListener(PetAbilityEvents::onUseStart);
        bus.addListener(PetAbilityEvents::onUseFinish);
        bus.addListener(ServerTickEvent.Post.class, event -> AppleShower.tickAll());
        bus.addListener(ServerStoppingEvent.class, event -> AppleShower.clear());
        bus.addListener(PetAbilityEvents::onEntityJoin);
    }

    private static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && AppleShower.isLeftover(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide() || !(projectile.getOwner() instanceof Player shooter)) {
            return;
        }
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity target) {
            IntegratedInventoryPetsNeoforgeItems.PET_FAIRIE.get().onProjectileHit(shooter, projectile, target);
        }
    }

    private static void onModdedProjectileHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }
        Entity direct = event.getSource().getDirectEntity();
        if (direct == null || direct instanceof LivingEntity) {
            return;
        }
        if (event.getSource().getEntity() instanceof Player shooter && direct != shooter) {
            IntegratedInventoryPetsNeoforgeItems.PET_FAIRIE.get().onProjectileHit(shooter, direct, target);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        FairiePetItem.tickGlamour(event.getEntity());
    }

    private static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            IntegratedInventoryPetsNeoforgeItems.PET_APPLE_COW.get().onEatingTick(player, event.getItem());
        }
    }

    private static void onUseStart(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            IntegratedInventoryPetsNeoforgeItems.PET_APPLE_COW.get().onEatingStarted(player, event.getItem());
        }
    }

    private static void onUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            IntegratedInventoryPetsNeoforgeItems.PET_APPLE_COW.get().onEatingFinished(player, event.getItem());
        }
    }
}
