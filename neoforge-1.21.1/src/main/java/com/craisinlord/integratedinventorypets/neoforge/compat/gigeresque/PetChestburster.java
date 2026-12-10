package com.craisinlord.integratedinventorypets.neoforge.compat.gigeresque;

import com.craisinlord.integratedinventorypets.neoforge.pet.PetTargets;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;
import java.util.function.BiConsumer;
import mods.cybercat.gigeresque.common.entity.impl.classic.ChestbursterEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;

public class PetChestburster extends ChestbursterEntity {
    private static final int LIFETIME = 400;
    private static final float BITE = 6.0F;
    private static final double SEEK = 10.0;
    private UUID owner;
    private int life;
    private ParticleOptions blood;

    public PetChestburster(EntityType<? extends PetChestburster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    void serve(ServerPlayer player, ParticleOptions blood) {
        owner = player.getUUID();
        this.blood = blood;
        setBirthStatus(true);
    }

    ServerPlayer owner() {
        return owner == null || getServer() == null ? null : getServer().getPlayerList().getPlayer(owner);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new BiteGoal());
        goalSelector.addGoal(2, new FollowGoal());
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || isRemoved()) {
            return;
        }
        ServerPlayer player = owner();
        if (player == null || player.level() != level || ++life >= LIFETIME) {
            if (blood != null) {
                level.sendParticles(blood, getX(), getY(0.5), getZ(), 10, 0.2, 0.1, 0.2, 0.0);
            }
            discard();
            return;
        }
        LivingEntity current = getTarget();
        if (tickCount % 10 == 0 || current == null || !current.isAlive()) {
            setTarget(level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SEEK),
                    candidate -> candidate != this && !(candidate instanceof PetChestburster) && !(candidate instanceof PetFacehugger)
                        && PetTargets.hostile(candidate, player))
                .stream()
                .min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(this)))
                .orElse(null));
        }
    }

    @Override
    public float getGrowthMultiplier() {
        return 0.0F;
    }

    @Override
    public LivingEntity growInto() {
        return null;
    }

    @Override
    protected void checkAndPerformEating(ItemEntity target) {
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

    private final class BiteGoal extends Goal {
        private int cooldown;

        private BiteGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            ServerPlayer player = owner();
            if (target == null || player == null) {
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (tickCount % 5 == 0) {
                getNavigation().moveTo(target, 1.6);
            }
            if (cooldown > 0) {
                cooldown--;
            }
            if (cooldown <= 0 && distanceTo(target) <= 1.4 + target.getBbWidth() * 0.5) {
                cooldown = 15;
                animationDispatcher.sendChomp();
                swing(InteractionHand.MAIN_HAND);
                target.invulnerableTime = 0;
                target.hurt(level().damageSources().indirectMagic(PetChestburster.this, player), BITE);
                if (blood != null && level() instanceof ServerLevel level) {
                    level.sendParticles(blood, target.getX(), target.getY(0.5), target.getZ(), 4, 0.2, 0.2, 0.2, 0.0);
                }
            }
        }
    }

    private final class FollowGoal extends Goal {
        private FollowGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            ServerPlayer player = owner();
            return getTarget() == null && player != null && distanceToSqr(player) > 36.0;
        }

        @Override
        public void tick() {
            ServerPlayer player = owner();
            if (player != null && tickCount % 10 == 0) {
                getNavigation().moveTo(player, 1.4);
            }
        }
    }
}
