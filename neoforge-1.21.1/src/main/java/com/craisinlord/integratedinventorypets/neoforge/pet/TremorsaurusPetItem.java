package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class TremorsaurusPetItem extends SkillPetItem {
    public static final String STUNNED = "tremorsaurus_stunned";
    private static final String ROAR = "tremorsaurus_roar";
    private static final int ROAR_COOLDOWN = 400;
    private static final int STUN_TICKS = 80;
    private static final int BOSS_STUN_TICKS = 20;
    private static final double ROAR_RANGE = 16.0;
    public static final float STUN_DAMAGE_BONUS = 1.5F;
    private static final float MIN_STOMP_FALL = 4.0F;

    public TremorsaurusPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/tremorsaurus", foodSource, 2);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasAlexsCaves();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.alexscaves";
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, ROAR)) {
            return false;
        }
        Holder<MobEffect> stun = CavesAssets.effect("stunned");
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ROAR_RANGE),
            candidate -> PetTargets.hittable(candidate, player) && !(candidate instanceof net.minecraft.world.entity.player.Player)
                && candidate.distanceTo(player) <= ROAR_RANGE)) {
            int ticks = PetRules.isBoss(target) ? BOSS_STUN_TICKS : STUN_TICKS;
            stun(target, player, stun, ticks);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), CavesAssets.sound("tremorsaurus_roar", SoundEvents.RAVAGER_ROAR),
            SoundSource.PLAYERS, 2.0F, 1.0F);
        cooldown(player, ROAR, ROAR_COOLDOWN);
        return true;
    }

    private static void stun(LivingEntity target, ServerPlayer player, Holder<MobEffect> stun, int ticks) {
        if (stun != null) {
            target.addEffect(new MobEffectInstance(stun, ticks, 0, false, true, true), player);
        } else {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, true, true), player);
        }
        if (target instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        PetMarks.mark(target, STUNNED, player.getUUID(), ticks);
    }

    public static boolean stomp(ServerPlayer player, float distance) {
        if (distance <= MIN_STOMP_FALL) {
            return true;
        }
        ServerLevel level = player.serverLevel();
        float fallen = Math.min(distance, 60.0F);
        double radius = Math.min(8.0, 2.0 + fallen / 3.0);
        float flat = fallen * 1.5F;
        float share = Math.min(0.3F, fallen * 0.02F);
        Holder<MobEffect> stun = CavesAssets.effect("stunned");
        Vec3 center = player.position();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius, 2.0, radius),
            candidate -> PetTargets.hostile(candidate, player) && candidate.distanceToSqr(center) <= radius * radius)) {
            boolean boss = PetRules.isBoss(target);
            float damage = flat + target.getMaxHealth() * (boss ? share * 0.2F : share);
            target.hurt(level.damageSources().playerAttack(player), damage);
            Vec3 away = target.position().subtract(center);
            Vec3 push = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(boss ? 0.2 : 0.6);
            target.setDeltaMovement(target.getDeltaMovement().add(push.x, boss ? 0.2 : 0.7, push.z));
            target.hurtMarked = true;
            if (!boss) {
                stun(target, player, stun, 20);
            }
        }
        BlockState ground = level.getBlockState(player.blockPosition().below());
        int count = Mth.clamp((int) (fallen * 6), 20, 120);
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), center.x, center.y + 0.1, center.z, count, radius * 0.4, 0.1, radius * 0.4, 0.2);
        }
        level.playSound(null, center.x, center.y, center.z, CavesAssets.sound("tremorsaurus_stomp", SoundEvents.GENERIC_EXPLODE.value()),
            SoundSource.PLAYERS, 1.5F, 0.9F);
        return true;
    }
}
