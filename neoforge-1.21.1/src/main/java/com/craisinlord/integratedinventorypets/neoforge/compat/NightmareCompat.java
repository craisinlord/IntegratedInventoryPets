package com.craisinlord.integratedinventorypets.neoforge.compat;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.nightmare.NightmareBiteEntity;
import com.craisinlord.antarchy.content.entity.nightmare.NightmarePortalEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class NightmareCompat {
    private NightmareCompat() {
    }

    public static void portal(ServerLevel level, Vec3 pos, float yaw, int lifetime) {
        NightmarePortalEntity portal = new NightmarePortalEntity(AntarchyObjects.NIGHTMARE_PORTAL.get(), level);
        portal.moveTo(pos.x, pos.y, pos.z, yaw, 0.0F);
        CompoundTag tag = portal.saveWithoutId(new CompoundTag());
        tag.putInt("LifetimeTicks", lifetime);
        tag.putInt("AgeTicks", 0);
        portal.load(tag);
        level.addFreshEntity(portal);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.3F, 0.95F + level.random.nextFloat() * 0.1F);
    }

    public static void bite(ServerLevel level, LivingEntity target) {
        NightmareBiteEntity.spawnTelegraphAt(level, target, false);
    }
}
