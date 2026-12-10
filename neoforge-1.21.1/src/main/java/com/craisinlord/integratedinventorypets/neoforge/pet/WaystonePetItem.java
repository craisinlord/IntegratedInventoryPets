package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.compat.WaystoneCompat;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

public class WaystonePetItem extends SkillPetItem {
    private static final String WARP = "waystone_warp";
    private static final String POCKET = "waystone_pocket";
    private static final String POCKET_KEY = IntegratedInventoryPets.MODID + ".pocket_waystone";
    private static final int WARP_COOLDOWN = 1200;
    private static final int POCKET_COOLDOWN = 6000;

    public WaystonePetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/waystone", foodSource, 2);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasWaystones();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.waystones";
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        return sneaking ? pocket(level, player, stack) : warp(player, stack);
    }

    private boolean warp(ServerPlayer player, ItemStack stack) {
        if (!ready(player, WARP)) {
            return false;
        }
        WaystoneCompat.openWarp(player, () -> {
            cooldown(player, WARP, WARP_COOLDOWN);
            consumeEnergy(stack, player);
        });
        return false;
    }

    private boolean pocket(ServerLevel level, ServerPlayer player, ItemStack stack) {
        if (!ready(player, POCKET)) {
            return false;
        }
        BlockPos spot = spot(level, player);
        if (spot == null) {
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.waystone.no_room"), true);
            return false;
        }
        MinecraftServer server = level.getServer();
        UUID previous = previous(stack);
        if (previous != null) {
            WaystoneCompat.remove(server, previous);
            Pockets.get(server).forget(previous);
        }
        Component name = Component.literal(player.getGameProfile().getName() + "'s Pocket Waystone");
        Optional<UUID> placed = WaystoneCompat.place(level, player, spot, name);
        if (placed.isEmpty()) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(POCKET_KEY));
            return false;
        }
        UUID id = placed.get();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putUUID(POCKET_KEY, id));
        Pockets.get(server).remember(id, player.getUUID());
        level.playSound(null, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 0.8F);
        player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.waystone.placed"), true);
        cooldown(player, POCKET, POCKET_COOLDOWN);
        return true;
    }

    private static UUID previous(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.hasUUID(POCKET_KEY) ? tag.getUUID(POCKET_KEY) : null;
    }

    private static BlockPos spot(ServerLevel level, Player player) {
        BlockPos feet = player.blockPosition();
        Direction facing = player.getDirection();
        for (Direction direction : new Direction[]{facing, facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite()}) {
            for (int dy : new int[]{0, 1, -1}) {
                BlockPos pos = feet.relative(direction).above(dy);
                if (fits(level, player, pos)) {
                    return pos;
                }
            }
        }
        return null;
    }

    private static boolean fits(ServerLevel level, Player player, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return level.mayInteract(player, pos) && replaceable(level, pos) && replaceable(level, pos.above())
            && below.isFaceSturdy(level, pos.below(), Direction.UP);
    }

    private static boolean replaceable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.canBeReplaced() && state.getFluidState().isEmpty() && level.getBlockEntity(pos) == null;
    }

    public static boolean protectedFrom(ServerLevel level, BlockPos pos, Player breaker) {
        if (breaker.isCreative() && breaker.hasPermissions(2)) {
            return false;
        }
        Optional<UUID> id = WaystoneCompat.waystoneAt(level, pos);
        if (id.isEmpty()) {
            return false;
        }
        UUID owner = Pockets.get(level.getServer()).owner(id.get());
        return owner != null && !owner.equals(breaker.getUUID());
    }

    public static final class Pockets extends SavedData {
        private static final String NAME = IntegratedInventoryPets.MODID + "_pocket_waystones";
        private final Map<UUID, UUID> owners = new HashMap<>();

        public static Pockets get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Pockets::new, Pockets::load), NAME);
        }

        private static Pockets load(CompoundTag tag, HolderLookup.Provider provider) {
            Pockets pockets = new Pockets();
            for (Tag entry : tag.getList("pockets", Tag.TAG_COMPOUND)) {
                CompoundTag pocket = (CompoundTag) entry;
                pockets.owners.put(pocket.getUUID("waystone"), pocket.getUUID("owner"));
            }
            return pockets;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            ListTag list = new ListTag();
            owners.forEach((waystone, owner) -> {
                CompoundTag pocket = new CompoundTag();
                pocket.putUUID("waystone", waystone);
                pocket.putUUID("owner", owner);
                list.add(pocket);
            });
            tag.put("pockets", list);
            return tag;
        }

        void remember(UUID waystone, UUID owner) {
            owners.put(waystone, owner);
            setDirty();
        }

        void forget(UUID waystone) {
            if (owners.remove(waystone) != null) {
                setDirty();
            }
        }

        UUID owner(UUID waystone) {
            return owners.get(waystone);
        }
    }
}
