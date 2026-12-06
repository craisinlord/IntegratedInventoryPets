package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.neoforge.registry.IntegratedInventoryPetsNeoforgeItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class NewPetEvents {
    private NewPetEvents() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(ServerTickEvent.Post.class, event -> StarLeaves.tickAll());
        bus.addListener(ServerStoppingEvent.class, event -> {
            StarLeaves.clear();
            FaqConverts.clear();
        });
        bus.addListener(ServerTickEvent.Post.class, event -> FaqConverts.tickAll());
        bus.addListener(LivingChangeTargetEvent.class, FaqConverts::onChangeTarget);
        bus.addListener(EventPriority.HIGH, false, LivingIncomingDamageEvent.class, FaqConverts::onIncomingDamage);
        bus.addListener(NewPetEvents::onEntityJoin);
        bus.addListener(EventPriority.HIGH, false, ProjectileImpactEvent.class, NewPetEvents::onProjectileImpact);
        bus.addListener(EventPriority.LOW, false, LivingIncomingDamageEvent.class, NewPetEvents::onLethalHit);
        bus.addListener(NewPetEvents::onTravel);
        bus.addListener(NewPetEvents::onPlayerTick);
    }

    private static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && StarLeaves.isLeftover(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (!event.getLevel().isClientSide()) {
            StarLeaves.onLoaded(event.getEntity());
            FaqConverts.onLoaded(event.getEntity());
        }
    }

    private static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide() || !(event.getRayTraceResult() instanceof EntityHitResult hit)
            || !(hit.getEntity() instanceof ServerPlayer player) || projectile.getOwner() == player) {
            return;
        }
        if (MagnetPetItem.deflecting(player)) {
            event.setCanceled(true);
            MagnetPetItem.deflect(player, projectile);
        }
    }

    private static void onLethalHit(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
            && IntegratedInventoryPetsNeoforgeItems.PET_MONOLITH.get().trySave(player, event.getSource(), event.getAmount())) {
            event.setCanceled(true);
        }
    }

    private static void onTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && IntegratedInventoryPetsNeoforgeItems.PET_DIMENSIONAL_DOOR.get().isAvailable()
            && DimensionalDoorPetItem.redirectExit(player, event.getDimension())) {
            event.setCanceled(true);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && IntegratedInventoryPetsNeoforgeItems.PET_DIMENSIONAL_DOOR.get().isAvailable()) {
            DimensionalDoorPetItem.tickPlayer(player);
        }
    }
}
