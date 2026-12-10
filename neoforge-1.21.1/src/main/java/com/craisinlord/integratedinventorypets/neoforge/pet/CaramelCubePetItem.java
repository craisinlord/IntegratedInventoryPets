package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;

public class CaramelCubePetItem extends SkillPetItem {
    private static final String CARAMELIZE = "caramel_cube_caramelize";
    private static final String SUGAR_RUSH = "caramel_cube_sugar_rush";
    private static final int CARAMELIZE_COOLDOWN = 3600;
    private static final int SUGAR_RUSH_COOLDOWN = 1200;
    private static final int SUGAR_RUSH_TICKS = 160;
    private static final int STICKY_TICKS = 20;
    private static final double RANGE = 16.0;
    private static final float MAX_DAMAGE = 200.0F;

    public CaramelCubePetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/caramel_cube", foodSource, 2);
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
        return sneaking ? sugarRush(level, player) : caramelize(level, player);
    }

    private boolean caramelize(ServerLevel level, ServerPlayer player) {
        if (!ready(player, CARAMELIZE)) {
            return false;
        }
        LivingEntity target = PetTargets.aim(level, player, RANGE,
            entity -> !(entity instanceof Player) && !PetRules.isBoss(entity) && PetTargets.hittable(entity, player));
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.caramel_cube.no_target"), true);
            return false;
        }
        drip(level, target);
        DamageSource source = level.damageSources().playerAttack(player);
        target.setLastHurtByPlayer(player);
        target.invulnerableTime = 0;
        if (target.getHealth() <= MAX_DAMAGE) {
            target.hurt(source, Float.MAX_VALUE);
            if (target.isAlive()) {
                target.setHealth(0.0F);
                target.die(source);
            }
        } else {
            target.hurt(source, MAX_DAMAGE);
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(), CavesAssets.sound("caramel_cube_big", SoundEvents.SLIME_SQUISH),
            SoundSource.PLAYERS, 1.2F, 1.0F);
        cooldown(player, CARAMELIZE, CARAMELIZE_COOLDOWN);
        return true;
    }

    private boolean sugarRush(ServerLevel level, ServerPlayer player) {
        if (!ready(player, SUGAR_RUSH)) {
            return false;
        }
        Holder<MobEffect> rush = CavesAssets.effect("sugar_rush");
        if (rush != null) {
            player.addEffect(new MobEffectInstance(rush, SUGAR_RUSH_TICKS, 0, false, true, true));
        } else {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SUGAR_RUSH_TICKS, 2, false, true, true));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), CavesAssets.sound("sugar_rush_enter", SoundEvents.PLAYER_LEVELUP),
            SoundSource.PLAYERS, 1.0F, 1.0F);
        cooldown(player, SUGAR_RUSH, SUGAR_RUSH_COOLDOWN);
        return true;
    }

    public static void stick(ServerLevel level, DamageSource source) {
        if (source.getDirectEntity() instanceof Projectile || !(source.getEntity() instanceof LivingEntity attacker)
            || source.getDirectEntity() != attacker || attacker instanceof Player) {
            return;
        }
        Holder<MobEffect> stun = CavesAssets.effect("stunned");
        if (stun != null) {
            attacker.addEffect(new MobEffectInstance(stun, STICKY_TICKS, 0, false, true, true));
        } else {
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STICKY_TICKS, 9, false, true, true));
        }
        drip(level, attacker);
    }

    private static void drip(ServerLevel level, LivingEntity target) {
        level.sendParticles(CavesAssets.particle("caramel_drop", ParticleTypes.DRIPPING_HONEY), target.getX(), target.getY(0.7), target.getZ(),
            16, target.getBbWidth() * 0.4, target.getBbHeight() * 0.3, target.getBbWidth() * 0.4, 0.0);
    }
}
