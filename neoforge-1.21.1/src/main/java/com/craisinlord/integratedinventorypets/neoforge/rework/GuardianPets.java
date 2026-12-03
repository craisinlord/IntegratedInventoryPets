package com.craisinlord.integratedinventorypets.neoforge.rework;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules.Pet;
import com.inventorypets.init.ModSoundEvents;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

final class GuardianPets {
    private static final ResourceLocation VITALITY = ResourceLocation.fromNamespaceAndPath(IntegratedInventoryPets.MODID, "heart_pet_vitality");
    private static final String LIFELINE_COOLDOWN = "heart_lifeline_cooldown";
    private static final String PULSE_COOLDOWN = "heart_pulse_cooldown";
    private static final String BLOCK_COOLDOWN = "shield_block_cooldown";
    private static final String BULWARK_COOLDOWN = "bulwark_cooldown";
    private static final double ALLY_RANGE = 12.0;
    private static final float LIFELINE_THRESHOLD = 0.3F;
    private static final float LIFELINE_HEAL = 12.0F;
    private static final int LIFELINE_COOLDOWN_TICKS = 1200;
    private static final int PULSE_COOLDOWN_TICKS = 1200;
    private static final int PULSE_TICKS = 200;
    private static final int BLOCK_COOLDOWN_TICKS = 600;
    private static final int BULWARK_TICKS = 160;
    private static final int BULWARK_COOLDOWN_TICKS = 900;
    private static final double BULWARK_RADIUS = 6.0;
    private static final Map<UUID, Bulwark> BULWARKS = new HashMap<>();

    private record Bulwark(ResourceKey<Level> level, long until) {
    }

    private GuardianPets() {
    }

    static void register(IEventBus bus) {
        PetAbilities.on(bus, EventPriority.HIGHEST, LivingIncomingDamageEvent.class, GuardianPets::onIncomingDamage);
        PetAbilities.on(bus, EventPriority.HIGH, ProjectileImpactEvent.class, GuardianPets::onProjectileImpact);
        PetAbilities.on(bus, EventPriority.NORMAL, LivingDamageEvent.Post.class, GuardianPets::onDamageTaken);
        PetAbilities.on(bus, EventPriority.NORMAL, PlayerTickEvent.Post.class, GuardianPets::onPlayerTick);
        PetAbilities.on(bus, EventPriority.NORMAL, PlayerInteractEvent.RightClickItem.class, GuardianPets::onRightClickItem);
        bus.addListener(ServerTickEvent.Post.class, event -> tickBulwarks(event.getServer()));
    }

    static void clear() {
        BULWARKS.clear();
    }

    private static boolean ally(Entity entity) {
        return entity instanceof Player || entity instanceof TamableAnimal tamed && tamed.isTame();
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        boolean active = Pet.HEART.active(player);
        if (active && !health.hasModifier(VITALITY)) {
            health.addTransientModifier(new AttributeModifier(VITALITY, 4.0, AttributeModifier.Operation.ADD_VALUE));
        } else if (!active && health.hasModifier(VITALITY)) {
            health.removeModifier(VITALITY);
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
    }

    private static void onDamageTaken(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || !victim.isAlive() || !ally(victim)) return;
        if (victim.getHealth() >= victim.getMaxHealth() * LIFELINE_THRESHOLD) return;
        for (Player guardian : level.getEntitiesOfClass(Player.class, victim.getBoundingBox().inflate(ALLY_RANGE), Entity::isAlive)) {
            if (!Pet.HEART.active(guardian) || !PetRules.ready(guardian, LIFELINE_COOLDOWN)) continue;
            PetRules.start(guardian, LIFELINE_COOLDOWN, LIFELINE_COOLDOWN_TICKS);
            victim.heal(LIFELINE_HEAL);
            level.sendParticles(ParticleTypes.HEART, victim.getX(), victim.getY() + victim.getBbHeight() + 0.3, victim.getZ(), 10, 0.5, 0.3, 0.5, 0.0);
            level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), ModSoundEvents.squeak.get(), SoundSource.PLAYERS, 0.6F, 1.0F);
            level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
            return;
        }
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        boolean heart = Pet.HEART.is(stack);
        boolean shield = Pet.SHIELD.is(stack);
        if (!heart && !shield) return;
        Pet pet = heart ? Pet.HEART : Pet.SHIELD;
        if (pet.disabled()) return;
        PetAbilities.cancel(event);
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!pet.awake(stack) && !player.isCreative()) return;
        if (heart) {
            pulse(player, stack);
        } else {
            bulwark(player, stack);
        }
    }

    private static void pulse(ServerPlayer player, ItemStack stack) {
        if (PetRules.recharging(player, PULSE_COOLDOWN)) return;
        ServerLevel level = player.serverLevel();
        List<LivingEntity> allies = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ALLY_RANGE),
                entity -> entity.isAlive() && ally(entity));
        for (LivingEntity ally : allies) {
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, PULSE_TICKS, 3), player);
            level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + ally.getBbHeight() + 0.3, ally.getZ(), 4, 0.4, 0.2, 0.4, 0.0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundEvents.squeak.get(), SoundSource.PLAYERS, 0.6F, 1.0F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.6F);
        PetRules.start(player, PULSE_COOLDOWN, PULSE_COOLDOWN_TICKS);
        PetRules.feedCost(player, stack);
    }

    private static void bulwark(ServerPlayer player, ItemStack stack) {
        if (PetRules.recharging(player, BULWARK_COOLDOWN)) return;
        ServerLevel level = player.serverLevel();
        BULWARKS.put(player.getUUID(), new Bulwark(level.dimension(), level.getGameTime() + BULWARK_TICKS));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundEvents.clang.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.4F);
        PetRules.start(player, BULWARK_COOLDOWN, BULWARK_COOLDOWN_TICKS);
        PetRules.feedCost(player, stack);
    }

    private static Player protector(LivingEntity entity, Entity attacker) {
        if (BULWARKS.isEmpty() || !ally(entity)) return null;
        for (Map.Entry<UUID, Bulwark> entry : BULWARKS.entrySet()) {
            if (entry.getValue().level() != entity.level().dimension() || entity.level().getGameTime() >= entry.getValue().until()) continue;
            Player owner = entity.level().getPlayerByUUID(entry.getKey());
            if (owner == null || owner == attacker || owner.distanceToSqr(entity) > BULWARK_RADIUS * BULWARK_RADIUS) continue;
            if (attacker instanceof Player && attacker.distanceToSqr(owner) <= BULWARK_RADIUS * BULWARK_RADIUS) continue;
            return owner;
        }
        return null;
    }

    private static boolean ranged(DamageSource source) {
        Entity direct = source.getDirectEntity();
        return source.is(DamageTypeTags.IS_PROJECTILE) || direct != null && direct != source.getEntity() && !(direct instanceof LivingEntity);
    }

    private static void deflect(ServerLevel level, Entity at) {
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, at.getX(), at.getY(), at.getZ(), 8, 0.2, 0.2, 0.2, 0.2);
        level.playSound(null, at.getX(), at.getY(), at.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    private static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (!(projectile.level() instanceof ServerLevel level)) return;
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)) return;
        if (projectile.getOwner() == target || protector(target, projectile.getOwner()) == null) return;
        event.setCanceled(true);
        deflect(level, projectile);
        projectile.discard();
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (ranged(source) && source.getEntity() != victim && protector(victim, source.getEntity()) != null) {
            event.setCanceled(true);
            if (source.getDirectEntity() != null) {
                deflect(level, source.getDirectEntity());
                if (source.getDirectEntity() instanceof Projectile projectile) projectile.discard();
            }
            return;
        }
        if (victim instanceof ServerPlayer player && event.getAmount() >= 1.0F && source.getEntity() != null && source.getEntity() != player
                && Pet.SHIELD.active(player) && PetRules.ready(player, BLOCK_COOLDOWN)) {
            event.setCanceled(true);
            PetRules.start(player, BLOCK_COOLDOWN, BLOCK_COOLDOWN_TICKS);
            deflect(level, player);
            level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0, player.getZ(), 15, 0.4, 0.5, 0.4, 0.1);
        }
    }

    private static void tickBulwarks(MinecraftServer server) {
        if (BULWARKS.isEmpty()) return;
        BULWARKS.entrySet().removeIf(entry -> {
            ServerLevel level = server.getLevel(entry.getValue().level());
            if (level == null || level.getGameTime() >= entry.getValue().until()) return true;
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            if (owner == null || owner.level() != level || !owner.isAlive()) return true;
            if (level.getGameTime() % 4 == 0) {
                for (int i = 0; i < 20; i++) {
                    double angle = i * Math.PI * 2.0 / 20.0 + level.getGameTime() * 0.05;
                    level.sendParticles(ParticleTypes.END_ROD, owner.getX() + Math.cos(angle) * BULWARK_RADIUS, owner.getY() + 1.0,
                            owner.getZ() + Math.sin(angle) * BULWARK_RADIUS, 1, 0.0, 0.3, 0.0, 0.0);
                }
            }
            return false;
        });
    }
}
