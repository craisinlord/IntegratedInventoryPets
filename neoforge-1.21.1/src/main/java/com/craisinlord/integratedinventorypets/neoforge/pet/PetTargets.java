package com.craisinlord.integratedinventorypets.neoforge.pet;

import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class PetTargets {
    private PetTargets() {
    }

    public static boolean friendly(Entity entity, Player owner) {
        if (entity == owner || entity.isAlliedTo(owner) || FaqConverts.workingFor(entity, owner)) {
            return true;
        }
        return entity instanceof OwnableEntity ownable && owner.getUUID().equals(ownable.getOwnerUUID());
    }

    public static boolean hittable(Entity entity, Player owner) {
        return entity instanceof LivingEntity living && living.isAlive() && !(entity instanceof ArmorStand)
            && !living.isSpectator() && !friendly(entity, owner);
    }

    public static boolean hostile(Entity entity, Player owner) {
        if (!hittable(entity, owner) || entity instanceof Player) {
            return false;
        }
        return entity instanceof Enemy || entity instanceof Mob mob && mob.getTarget() == owner;
    }

    public static LivingEntity aim(ServerLevel level, Player player, double range, Predicate<Entity> filter) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        HitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        AABB area = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, area, filter, eye.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }
}
