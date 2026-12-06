package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.compat.DimDoorsCompat;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MonolithPetItem extends SkillPetItem {
    public static final TagKey<EntityType<?>> BANISH_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE,
        IntegratedInventoryPets.id("monolith_banish_blacklist"));

    private static final String BANISH = "monolith_banish";
    private static final String SAVE = "monolith_limbo_save";
    private static final int BANISH_COOLDOWN = 3600;
    private static final int SAVE_COOLDOWN = 6000;
    private static final double BANISH_RANGE = 24.0;

    public MonolithPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/monolith", foodSource, 3);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasDimensionalDoors();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.dimdoors";
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, BANISH)) {
            return false;
        }
        LivingEntity target = aim(level, player);
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.monolith.no_target"), true);
            return false;
        }
        Vec3 at = target.position();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, target.getY(0.5), at.z, 40, target.getBbWidth() * 0.5, target.getBbHeight() * 0.5,
            target.getBbWidth() * 0.5, 0.05);
        level.sendParticles(ParticleTypes.SMOKE, at.x, target.getY(0.5), at.z, 20, 0.3, 0.6, 0.3, 0.02);
        if (!DimDoorsCompat.sendToLimbo(target)) {
            return false;
        }
        level.playSound(null, at.x, at.y, at.z, sound("they_stare_back", SoundEvents.ENDERMAN_TELEPORT), SoundSource.PLAYERS, 1.0F, 0.8F);
        cooldown(player, BANISH, BANISH_COOLDOWN);
        return true;
    }

    private static LivingEntity aim(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(BANISH_RANGE));
        HitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        AABB area = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, area,
            entity -> banishable(entity, player), eye.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    private static boolean banishable(Entity entity, Player player) {
        if (!(entity instanceof LivingEntity) || entity instanceof Player || !PetTargets.hittable(entity, player)) {
            return false;
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null) {
            return false;
        }
        return !PetRules.isBoss(entity) && !entity.getType().is(BANISH_BLACKLIST);
    }

    public boolean trySave(ServerPlayer player, DamageSource source, float amount) {
        if (amount < player.getHealth() + player.getAbsorptionAmount() || source.is(DamageTypes.GENERIC_KILL)
            || (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypes.FELL_OUT_OF_WORLD))) {
            return false;
        }
        if (!hasActivePet(player) || DimDoorsCompat.inLimbo(player.level()) || PetRules.remaining(player, SAVE) > 0L) {
            return false;
        }
        ServerLevel from = player.serverLevel();
        Vec3 at = player.position();
        player.setHealth(player.getMaxHealth() * 0.5F);
        player.clearFire();
        player.resetFallDistance();
        if (!DimDoorsCompat.sendToLimbo(player)) {
            return false;
        }
        from.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.0, at.z, 60, 0.4, 0.8, 0.4, 0.1);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false, true));
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound("they_stare_back", SoundEvents.ENDERMAN_STARE),
            SoundSource.PLAYERS, 1.0F, 1.0F);
        PetRules.start(player, SAVE, SAVE_COOLDOWN);
        spendEnergy(player, 1);
        return true;
    }

    private static SoundEvent sound(String name, SoundEvent fallback) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath(OptionalMods.DIMENSIONAL_DOORS, name));
        return event != null ? event : fallback;
    }
}
