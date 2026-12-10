package com.craisinlord.integratedinventorypets.neoforge.compat;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.MutableWaystone;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneStyles;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.blay09.mods.waystones.core.WaystoneManagerImpl;
import net.blay09.mods.waystones.core.WaystoneSyncManager;
import net.blay09.mods.waystones.menu.ModMenus;
import net.blay09.mods.waystones.menu.WaystoneSelectionListBuilder;
import net.blay09.mods.waystones.requirement.NoRequirement;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class WaystoneCompat {
    private WaystoneCompat() {
    }

    public static void registerFreeTravel(Predicate<Player> freeTravel) {
        Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, event -> {
            if (event.getContext().getEntity() instanceof Player player && freeTravel.test(player)) {
                event.setRequirements(NoRequirement.INSTANCE);
            }
        });
    }

    public static void openWarp(ServerPlayer player, Runnable onTeleport) {
        Balm.getNetworking().openGui(player, new WaystoneSelectionListBuilder(player).withTargetsForPlayer()
            .withPostTeleportHandler(context -> onTeleport.run())
            .buildMenuProvider(ModMenus.warpStoneSelection.get(), Component.translatable("container.waystones.waystone_selection")));
    }

    public static Optional<UUID> place(ServerLevel level, ServerPlayer owner, BlockPos pos, Component name) {
        Optional<Waystone> placed = WaystonesAPI.placeWaystone(level, pos, WaystoneStyles.DEFAULT);
        if (placed.isEmpty()) {
            return Optional.empty();
        }
        Waystone waystone = placed.get();
        if (waystone instanceof MutableWaystone mutable) {
            mutable.setName(name);
            mutable.setVisibility(WaystoneVisibility.GLOBAL);
            mutable.setOwnerUid(owner.getUUID());
            mutable.setOwnerUsername(owner.getGameProfile().getName());
        }
        WaystoneManagerImpl.get(level.getServer()).updateWaystone(waystone);
        WaystoneSyncManager.sendWaystoneUpdateToAll(level.getServer(), waystone);
        WaystonesAPI.activateWaystone(owner, waystone);
        return Optional.of(waystone.getWaystoneUid());
    }

    public static void remove(MinecraftServer server, UUID id) {
        Optional<Waystone> found = WaystonesAPI.getWaystone(server, id);
        if (found.isEmpty()) {
            return;
        }
        Waystone waystone = found.get();
        ServerLevel level = server.getLevel(waystone.getDimension());
        BlockPos pos = waystone.getPos();
        if (level != null && WaystonesAPI.getWaystoneAt(level, pos).filter(at -> at.getWaystoneUid().equals(id)).isPresent()) {
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
            level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), flags);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
        }
        if (WaystonesAPI.getWaystone(server, id).isPresent()) {
            WaystoneSyncManager.sendWaystoneRemovalToAll(server, waystone, true);
            WaystonesAPI.removeWaystoneFromDatabase(server, waystone);
        }
    }

    public static Optional<UUID> waystoneAt(ServerLevel level, BlockPos pos) {
        return WaystonesAPI.getWaystoneAt(level, pos).map(Waystone::getWaystoneUid);
    }
}
