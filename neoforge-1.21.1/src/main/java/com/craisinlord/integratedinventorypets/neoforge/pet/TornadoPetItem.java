package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.compat.TornadoCompat;
import com.craisinlord.integratedinventorypets.neoforge.registry.IntegratedInventoryPetsNeoforgeItems;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class TornadoPetItem extends SkillPetItem {
    private static final String SUMMON = "tornado_summon";
    private static final String CLEAR = "tornado_clear";
    private static final int SUMMON_COOLDOWN = 1800;
    private static final int CLEAR_COOLDOWN = 2400;
    private static final int TORNADO_TICKS = 600;
    private static final double CLEAR_RANGE = 256.0;
    private static final double SPEED = 0.45;
    private static final Map<Long, Steer> STEERED = new HashMap<>();

    private record Steer(ServerLevel level, UUID owner, long expires) {
    }

    public TornadoPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/tornado", foodSource, 2);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasWeather2();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.weather2";
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        return sneaking ? clearSkies(level, player) : summon(level, player);
    }

    private boolean summon(ServerLevel level, ServerPlayer player) {
        if (!ready(player, SUMMON)) {
            return false;
        }
        Iterator<Map.Entry<Long, Steer>> iterator = STEERED.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, Steer> entry = iterator.next();
            if (entry.getValue().owner().equals(player.getUUID())) {
                TornadoCompat.remove(entry.getValue().level(), entry.getKey());
                iterator.remove();
            }
        }
        Vec3 at = player.position();
        long id = TornadoCompat.summon(level, player, at);
        STEERED.put(id, new Steer(level, player.getUUID(), level.getGameTime() + TORNADO_TICKS));
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 2.0F, 0.6F);
        cooldown(player, SUMMON, SUMMON_COOLDOWN);
        return true;
    }

    private boolean clearSkies(ServerLevel level, ServerPlayer player) {
        if (!ready(player, CLEAR)) {
            return false;
        }
        TornadoCompat.clearAround(level, player.position(), CLEAR_RANGE);
        STEERED.entrySet().removeIf(entry -> entry.getValue().level() == level && !TornadoCompat.exists(level, entry.getKey()));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.5F, 1.4F);
        cooldown(player, CLEAR, CLEAR_COOLDOWN);
        return true;
    }

    public static boolean isPetStorm(Object storm) {
        return storm != null && STEERED.containsKey(TornadoCompat.id(storm));
    }

    public static boolean steer(Object storm) {
        Steer steer = STEERED.get(TornadoCompat.id(storm));
        if (steer == null) {
            return false;
        }
        ServerPlayer owner = steer.level().getServer().getPlayerList().getPlayer(steer.owner());
        if (owner == null || owner.level() != steer.level()) {
            return true;
        }
        Vec3 pos = TornadoCompat.pos(storm);
        Vec3 goal = owner.position();
        Vec3 flat = new Vec3(goal.x - pos.x, 0.0, goal.z - pos.z);
        double distance = flat.length();
        Vec3 next = distance <= SPEED ? new Vec3(goal.x, pos.y, goal.z) : pos.add(flat.scale(SPEED / distance));
        TornadoCompat.moveTo(storm, next);
        return true;
    }

    public static boolean keepsBlock(Object storm, BlockState state) {
        return isPetStorm(storm) && (state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS) || state.is(Blocks.FARMLAND)
            || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.PUMPKIN) || state.is(Blocks.MELON));
    }

    public static boolean spared(Object storm, Entity entity) {
        Steer steer = storm == null ? null : STEERED.get(TornadoCompat.id(storm));
        if (steer != null) {
            ServerPlayer owner = steer.level().getServer().getPlayerList().getPlayer(steer.owner());
            return owner == null || !PetTargets.hostile(entity, owner) || PetRules.isBoss(entity);
        }
        return entity instanceof Player player && IntegratedInventoryPetsNeoforgeItems.PET_TORNADO.get().hasActivePet(player);
    }

    public static void tickAll(MinecraftServer server) {
        if (STEERED.isEmpty() || server.getTickCount() % 20 != 0) {
            return;
        }
        Iterator<Map.Entry<Long, Steer>> iterator = STEERED.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, Steer> entry = iterator.next();
            Steer steer = entry.getValue();
            if (!TornadoCompat.exists(steer.level(), entry.getKey())) {
                iterator.remove();
            } else if (steer.level().getGameTime() >= steer.expires() || server.getPlayerList().getPlayer(steer.owner()) == null) {
                TornadoCompat.remove(steer.level(), entry.getKey());
                iterator.remove();
            }
        }
    }

    public static void clear() {
        for (Map.Entry<Long, Steer> entry : STEERED.entrySet()) {
            TornadoCompat.remove(entry.getValue().level(), entry.getKey());
        }
        STEERED.clear();
    }
}
