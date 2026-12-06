package com.craisinlord.integratedinventorypets.neoforge.compat;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.google.gson.JsonObject;
import dev.creoii.luckyblock.LuckyBlockContainer;
import dev.creoii.luckyblock.LuckyBlockMod;
import dev.creoii.luckyblock.block.LuckyBlock;
import dev.creoii.luckyblock.outcome.Outcome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Tuple;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class LuckyBlockCompat {
    private static final String PREFERRED = "lucky";

    private LuckyBlockCompat() {
    }

    public static boolean open(ServerLevel level, ServerPlayer player, int luck) {
        LuckyBlockContainer container = container();
        if (container == null || container.getBlock() == null) {
            return false;
        }
        Vec3 front = player.position().add(player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(2.0));
        BlockPos pos = BlockPos.containing(front.x, player.getY(), front.z);
        BlockState state = container.getBlock().defaultBlockState()
            .setValue(LuckyBlock.LUCK, Math.max(0, Math.min(200, luck + 100)));
        try {
            Tuple<ResourceLocation, JsonObject> roll = LuckyBlockMod.OUTCOME_MANAGER.getRandomOutcome(container.getBlock().getNamespace(),
                level.getRandom(), luck, player);
            if (roll == null) {
                return false;
            }
            Outcome.Context context = new Outcome.Context(level, pos, state, player);
            Outcome outcome = LuckyBlockMod.OUTCOME_MANAGER.parseJsonOutcome(roll.getB(), context);
            if (outcome == null) {
                return false;
            }
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.3);
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 1.0F, 1.4F);
            outcome.runOutcome(context);
            return true;
        } catch (RuntimeException e) {
            IntegratedInventoryPets.LOGGER.error("Lucky Block pet outcome failed", e);
            return false;
        }
    }

    private static LuckyBlockContainer container() {
        if (LuckyBlockMod.luckyBlockManager == null) {
            return null;
        }
        LuckyBlockContainer preferred = LuckyBlockMod.luckyBlockManager.getContainer(PREFERRED);
        if (preferred != null) {
            return preferred;
        }
        LuckyBlockContainer[] all = LuckyBlockMod.luckyBlockManager.getAllContainers();
        return all.length > 0 ? all[0] : null;
    }
}
