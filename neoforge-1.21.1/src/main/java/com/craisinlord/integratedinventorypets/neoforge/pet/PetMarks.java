package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public final class PetMarks {
    private static final String ROOT = IntegratedInventoryPets.MODID + ".marks";

    private PetMarks() {
    }

    public static void mark(Entity entity, String key, UUID owner, long ticks) {
        CompoundTag data = entity.getPersistentData();
        CompoundTag marks = data.getCompound(ROOT);
        CompoundTag mark = new CompoundTag();
        mark.putUUID("owner", owner);
        mark.putLong("until", entity.level().getGameTime() + ticks);
        marks.put(key, mark);
        data.put(ROOT, marks);
    }

    public static boolean marked(Entity entity, String key) {
        return mark(entity, key) != null;
    }

    public static boolean markedBy(Entity entity, String key, Entity owner) {
        CompoundTag mark = mark(entity, key);
        return mark != null && owner != null && mark.getUUID("owner").equals(owner.getUUID());
    }

    public static void clear(Entity entity, String key) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(ROOT)) {
            return;
        }
        CompoundTag marks = data.getCompound(ROOT);
        marks.remove(key);
        if (marks.isEmpty()) {
            data.remove(ROOT);
        }
    }

    private static CompoundTag mark(Entity entity, String key) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(ROOT)) {
            return null;
        }
        CompoundTag marks = data.getCompound(ROOT);
        if (!marks.contains(key)) {
            return null;
        }
        CompoundTag mark = marks.getCompound(key);
        if (mark.getLong("until") <= entity.level().getGameTime() || !mark.hasUUID("owner")) {
            marks.remove(key);
            if (marks.isEmpty()) {
                data.remove(ROOT);
            }
            return null;
        }
        return mark;
    }
}
