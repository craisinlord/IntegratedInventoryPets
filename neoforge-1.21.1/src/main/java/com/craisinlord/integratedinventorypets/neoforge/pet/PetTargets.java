package com.craisinlord.integratedinventorypets.neoforge.pet;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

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
}
