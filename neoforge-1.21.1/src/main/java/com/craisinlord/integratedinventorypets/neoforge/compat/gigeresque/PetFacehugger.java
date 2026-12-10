package com.craisinlord.integratedinventorypets.neoforge.compat.gigeresque;

import java.util.UUID;
import java.util.function.BiConsumer;
import mods.cybercat.gigeresque.common.entity.ai.goals.attack.FacehuggerRunToTargetGoal;
import mods.cybercat.gigeresque.common.entity.ai.goals.attack.LungeAtTargetGoal;
import mods.cybercat.gigeresque.common.entity.impl.classic.FacehuggerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;

public class PetFacehugger extends FacehuggerEntity {
    private static final int GIVE_UP_TICKS = 100;
    private UUID host;

    public PetFacehugger(EntityType<? extends PetFacehugger> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    void hunt(LivingEntity target) {
        host = target.getUUID();
        setTarget(target);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FacehuggerRunToTargetGoal(this, 1.3F, 0));
        goalSelector.addGoal(1, new LungeAtTargetGoal(this, 0.9F, 20, 5.0).setOnLungeCallback(this::runLungeAnimation));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || isRemoved()) {
            return;
        }
        Entity found = host == null ? null : level.getEntity(host);
        if (!(found instanceof LivingEntity target) || !target.isAlive()) {
            discard();
            return;
        }
        if (getVehicle() == target) {
            return;
        }
        setTarget(target);
        double reach = 0.8 + target.getBbWidth() * 0.5;
        if (distanceTo(target) <= reach || tickCount >= GIVE_UP_TICKS) {
            if (tickCount >= GIVE_UP_TICKS) {
                moveTo(target.getX(), target.getY(), target.getZ());
            }
            grabTarget(target);
        }
    }

    @Override
    public void handleAttachmentToHost() {
        ticksAttachedToHost = isAttachedToHost() ? ticksAttachedToHost + 1.0F : -1.0F;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL)) {
            discard();
        }
        return false;
    }

    @Override
    public void die(DamageSource source) {
        discard();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> consumer) {
    }
}
