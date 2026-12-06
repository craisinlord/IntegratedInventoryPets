package com.craisinlord.integratedinventorypets.neoforge.compat;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import java.util.UUID;
import net.minecraft.core.Rotations;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.dimdev.dimdoors.api.rift.target.EntityTarget;
import org.dimdev.dimdoors.api.util.Location;
import org.dimdev.dimdoors.api.util.TeleportUtil;
import org.dimdev.dimdoors.pockets.PocketGenerator;
import org.dimdev.dimdoors.world.ModDimensions;
import org.dimdev.dimdoors.world.level.registry.DimensionalRegistry;
import org.dimdev.dimdoors.world.pocket.VirtualLocation;
import org.dimdev.dimdoors.world.pocket.type.Pocket;
import org.dimdev.dimdoors.world.pocket.type.PrivatePocket;

public final class DimDoorsCompat {
    private DimDoorsCompat() {
    }

    public static boolean inLimbo(Level level) {
        return ModDimensions.isLimboDimension(level);
    }

    public static boolean inPocket(Level level) {
        return ModDimensions.isPocketDimension(level);
    }

    public static boolean inPersonalPocket(Level level) {
        return ModDimensions.isPrivatePocketDimension(level);
    }

    public static boolean sendToLimbo(Entity entity) {
        ServerLevel limbo = ModDimensions.LIMBO_DIMENSION;
        if (limbo == null) {
            return false;
        }
        return TeleportUtil.teleportRandom(entity, limbo, 512.0) != null;
    }

    public static boolean enterPocket(Entity entity, UUID pocketOwner) {
        try {
            PrivatePocket pocket = DimensionalRegistry.getPrivateRegistry().getPrivatePocket(pocketOwner);
            Location entrance = pocket == null ? null : DimensionalRegistry.getRiftRegistry().getPocketEntrance(pocket);
            if (entrance == null) {
                pocket = generate(entity, pocketOwner);
                entrance = pocket == null ? null : DimensionalRegistry.getRiftRegistry().getPocketEntrance(pocket);
            }
            if (entrance == null || !(entrance.getBlockEntity() instanceof EntityTarget target)) {
                return false;
            }
            return target.receiveEntity(entity, Vec3.ZERO, new Rotations(0.0F, 0.0F, 0.0F), Vec3.ZERO, null);
        } catch (RuntimeException e) {
            IntegratedInventoryPets.LOGGER.error("Dimensional Door pet could not open its pocket", e);
            return false;
        }
    }

    private static PrivatePocket generate(Entity entity, UUID pocketOwner) {
        Pocket<?, ?> generated = PocketGenerator.generatePrivatePocketV2(
            new VirtualLocation(entity.level().dimension(), entity.getBlockX(), entity.getBlockZ(), -1));
        if (!(generated instanceof PrivatePocket pocket) || DimensionalRegistry.getRiftRegistry().getPocketEntrance(pocket) == null) {
            return null;
        }
        DimensionalRegistry.getPrivateRegistry().setPrivatePocketID(pocketOwner, pocket);
        return pocket;
    }
}
