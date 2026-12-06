package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MagnetPetItem extends SkillPetItem {
    private static final String PULL = "magnet_pull";
    private static final String PUSH = "magnet_push";
    private static final String DEFLECT = "magnet_deflect";
    private static final int PULL_COOLDOWN = 160;
    private static final int PUSH_COOLDOWN = 240;
    private static final int DEFLECT_TICKS = 60;
    private static final double ITEM_RANGE = 8.0;
    private static final double PULL_RANGE = 16.0;
    private static final double PULL_CONE = 0.5;
    private static final double PUSH_RANGE = 6.0;
    private static final float METAL_DAMAGE = 6.0F;

    public MagnetPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/magnet", foodSource, 3);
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
    protected void onActiveTick(ItemStack stack, ServerLevel level, Player player) {
        if (level.getGameTime() % 2L != 0L || player.isSpectator()) {
            return;
        }
        Vec3 target = player.position().add(0.0, player.getBbHeight() * 0.4, 0.0);
        AABB area = player.getBoundingBox().inflate(ITEM_RANGE);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area, item -> item.isAlive() && !item.hasPickUpDelay())) {
            attract(item, target);
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, area, Entity::isAlive)) {
            attract(orb, target);
        }
    }

    private static void attract(Entity entity, Vec3 target) {
        Vec3 offset = target.subtract(entity.position());
        double distance = offset.length();
        if (distance < 0.8 || distance > ITEM_RANGE + 1.0) {
            return;
        }
        entity.setDeltaMovement(offset.normalize().scale(Math.min(0.6, 0.15 + distance * 0.06)));
        entity.hasImpulse = true;
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        String key = sneaking ? PUSH : PULL;
        if (!ready(player, key)) {
            return false;
        }
        if (sneaking) {
            push(level, player);
        } else {
            pull(level, player);
        }
        cooldown(player, key, sneaking ? PUSH_COOLDOWN : PULL_COOLDOWN);
        return true;
    }

    private static void pull(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 center = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0);
        ParticleOptions flow = particle("scarlet_magnetic_flow");
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(PULL_RANGE),
            candidate -> PetTargets.hostile(candidate, player) && !PetRules.isBoss(candidate))) {
            Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(eye);
            if (to.length() > PULL_RANGE || to.normalize().dot(look) < PULL_CONE || !player.hasLineOfSight(target)) {
                continue;
            }
            boolean metal = metalArmor(target);
            Vec3 toward = center.subtract(target.position());
            double strength = Math.min(2.2, 0.35 + toward.length() * 0.11) * (metal ? 1.5 : 1.0);
            target.setDeltaMovement(toward.normalize().scale(strength).add(0.0, 0.25, 0.0));
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4), player);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1), player);
            if (metal) {
                target.hurt(level.damageSources().playerAttack(player), METAL_DAMAGE);
            }
            if (flow != null) {
                level.sendParticles(flow, target.getX(), target.getY(0.5), target.getZ(), 0, center.x, center.y, center.z, 1.0);
                level.sendParticles(flow, target.getX(), target.getY(0.8), target.getZ(), 0, center.x, center.y, center.z, 1.0);
            } else {
                level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.5), target.getZ(), 8, 0.3, 0.3, 0.3, 0.1);
            }
        }
        orbit(level, player, "scarlet_magnetic_orbit");
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound("resistor_shield_spin", SoundEvents.BEACON_ACTIVATE), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void push(ServerLevel level, ServerPlayer player) {
        Vec3 center = player.position();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(PUSH_RANGE),
            candidate -> PetTargets.hostile(candidate, player))) {
            Vec3 away = target.position().subtract(center);
            double distance = away.length();
            if (distance > PUSH_RANGE) {
                continue;
            }
            Vec3 direction = distance < 0.1 ? player.getLookAngle() : away.normalize();
            double strength = (PetRules.isBoss(target) ? 0.6 : 2.0) * (metalArmor(target) ? 1.4 : 1.0);
            target.setDeltaMovement(direction.scale(strength).add(0.0, 0.45, 0.0));
            target.hurtMarked = true;
        }
        PetRules.start(player, DEFLECT, DEFLECT_TICKS);
        orbit(level, player, "azure_magnetic_orbit");
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound("resistor_shield_slam", SoundEvents.WARDEN_SONIC_BOOM), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static boolean deflecting(Player player) {
        return PetRules.remaining(player, DEFLECT) > 0L;
    }

    public static void deflect(ServerPlayer player, Projectile projectile) {
        Vec3 center = player.getBoundingBox().getCenter();
        Vec3 away = projectile.position().subtract(center);
        Vec3 direction = away.lengthSqr() > 1.0E-4 ? away.normalize() : player.getLookAngle();
        double speed = Math.max(projectile.getDeltaMovement().length(), 1.0);
        Vec3 start = center.add(direction.scale(player.getBbWidth() + 0.9));
        projectile.setPos(start.x, start.y, start.z);
        projectile.setOwner(player);
        if (projectile instanceof AbstractHurtingProjectile hurting) {
            hurting.setDeltaMovement(direction.scale(speed));
            hurting.accelerationPower = Math.max(hurting.accelerationPower, 0.1);
        } else {
            projectile.shoot(direction.x, direction.y, direction.z, (float) speed, 0.0F);
        }
        projectile.hasImpulse = true;
        ParticleOptions flow = particle("azure_magnetic_flow");
        if (flow != null) {
            player.serverLevel().sendParticles(flow, start.x, start.y, start.z, 0, start.x + direction.x * 3.0, start.y + direction.y * 3.0,
                start.z + direction.z * 3.0, 1.0);
        }
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.7F, 1.6F);
    }

    private static void orbit(ServerLevel level, Player player, String name) {
        ParticleOptions orbit = particle(name);
        if (orbit == null) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(1.0), player.getZ(), 20, 0.6, 0.6, 0.6, 0.1);
            return;
        }
        for (int i = 0; i < 16; i++) {
            level.sendParticles(orbit, player.getX() + (player.getRandom().nextDouble() - 0.5) * 2.0, player.getY(0.5) + (player.getRandom().nextDouble() - 0.5) * 2.0,
                player.getZ() + (player.getRandom().nextDouble() - 0.5) * 2.0, 0, player.getX(), player.getY(0.5), player.getZ(), 1.0);
        }
    }

    private static boolean metalArmor(LivingEntity entity) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
                continue;
            }
            if (entity.getItemBySlot(slot).getItem() instanceof ArmorItem armor
                && (armor.getMaterial().is(ArmorMaterials.IRON) || armor.getMaterial().is(ArmorMaterials.CHAIN)
                || armor.getMaterial().is(ArmorMaterials.GOLD) || armor.getMaterial().is(ArmorMaterials.NETHERITE))) {
                return true;
            }
        }
        return false;
    }

    private static ParticleOptions particle(String name) {
        return BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.fromNamespaceAndPath(OptionalMods.ALEXS_CAVES, name)) instanceof ParticleOptions options
            ? options : null;
    }

    private static SoundEvent sound(String name, SoundEvent fallback) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath(OptionalMods.ALEXS_CAVES, name));
        return event != null ? event : fallback;
    }
}
