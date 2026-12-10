package com.craisinlord.integratedinventorypets.neoforge.compat;

import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.FissurePrimalMagmaBlock;
import com.github.alexmodguy.alexscaves.server.entity.item.TephraEntity;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class LuxtructosaurusCompat {
    private LuxtructosaurusCompat() {
    }

    public static void tephra(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 velocity, float scale, UUID arcTowards, String tag) {
        TephraEntity tephra = new TephraEntity(level, owner);
        tephra.setPos(from);
        tephra.setMaxScale(scale);
        tephra.shoot(velocity.x, velocity.y, velocity.z, (float) velocity.length(), 1.0F);
        if (arcTowards != null) {
            tephra.setArcingTowards(arcTowards);
        }
        tephra.addTag(tag);
        level.addFreshEntity(tephra);
    }

    public static boolean isTephra(Entity entity) {
        return entity instanceof TephraEntity;
    }

    public static BlockState fissure() {
        return ACBlockRegistry.FISSURE_PRIMAL_MAGMA.get().defaultBlockState().setValue(FissurePrimalMagmaBlock.REGEN_HEIGHT, 0);
    }
}
