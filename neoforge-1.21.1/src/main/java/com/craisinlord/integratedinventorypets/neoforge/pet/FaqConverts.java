package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class FaqConverts {
    public static final String TAG = IntegratedInventoryPets.MODID + ".leafy_convert";
    private static final int CONVERT_TICKS = 600;
    private static final double SEEK_RANGE = 16.0;
    private static final Map<UUID, Convert> CONVERTS = new HashMap<>();

    private record Convert(ServerLevel level, UUID owner, long until) {
    }

    private FaqConverts() {
    }

    static void convert(ServerLevel level, Mob mob, UUID owner) {
        CONVERTS.put(mob.getUUID(), new Convert(level, owner, level.getGameTime() + CONVERT_TICKS));
        mob.addTag(TAG);
        mob.setTarget(null);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY(0.6), mob.getZ(), 15, mob.getBbWidth() * 0.5, mob.getBbHeight() * 0.4,
            mob.getBbWidth() * 0.5, 0.0);
    }

    public static boolean workingFor(Entity entity, Player owner) {
        Convert convert = CONVERTS.get(entity.getUUID());
        return convert != null && convert.owner().equals(owner.getUUID());
    }

    private static boolean sameSide(Entity entity, Convert convert) {
        Convert other = CONVERTS.get(entity.getUUID());
        return other != null && other.owner().equals(convert.owner());
    }

    private static boolean badTarget(LivingEntity target, Convert convert) {
        if (target instanceof Player || sameSide(target, convert)) {
            return true;
        }
        Player owner = convert.level().getPlayerByUUID(convert.owner());
        return owner != null && PetTargets.friendly(target, owner);
    }

    private static LivingEntity findEnemy(Mob mob, Convert convert) {
        Player owner = convert.level().getPlayerByUUID(convert.owner());
        return convert.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(SEEK_RANGE),
                candidate -> candidate != mob && candidate.isAlive() && candidate instanceof Enemy && !badTarget(candidate, convert))
            .stream()
            .min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(mob)
                - (owner != null && candidate instanceof Mob hostile && hostile.getTarget() == owner ? 10000.0 : 0.0)))
            .orElse(null);
    }

    private static void release(Entity entity) {
        if (entity instanceof Mob mob && mob.getTags().remove(TAG)) {
            mob.setTarget(null);
        }
    }

    public static void tickAll() {
        Iterator<Map.Entry<UUID, Convert>> iterator = CONVERTS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Convert> entry = iterator.next();
            Convert convert = entry.getValue();
            Entity entity = convert.level().getEntity(entry.getKey());
            long now = convert.level().getGameTime();
            if (!(entity instanceof Mob mob) || !mob.isAlive() || now >= convert.until()) {
                if (entity != null) {
                    release(entity);
                }
                iterator.remove();
                continue;
            }
            if (now % 10L != 0L) {
                continue;
            }
            LivingEntity target = mob.getTarget();
            if (target == null || !target.isAlive() || badTarget(target, convert)) {
                mob.setTarget(findEnemy(mob, convert));
            }
            convert.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + mob.getBbHeight() + 0.3, mob.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
        }
    }

    public static void onChangeTarget(LivingChangeTargetEvent event) {
        Convert convert = CONVERTS.get(event.getEntity().getUUID());
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (convert != null && target != null && badTarget(target, convert)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker == null || !(event.getEntity() instanceof Player player)) {
            return;
        }
        if (workingFor(attacker, player)) {
            event.setCanceled(true);
        }
    }

    public static void onLoaded(Entity entity) {
        if (entity.getTags().contains(TAG) && !CONVERTS.containsKey(entity.getUUID())) {
            release(entity);
        }
    }

    public static void clear() {
        CONVERTS.forEach((id, convert) -> {
            Entity entity = convert.level().getEntity(id);
            if (entity != null) {
                release(entity);
            }
        });
        CONVERTS.clear();
    }
}
