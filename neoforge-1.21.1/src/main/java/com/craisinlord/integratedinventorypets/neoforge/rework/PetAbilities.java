package com.craisinlord.integratedinventorypets.neoforge.rework;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules.Pet;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules.PetState;
import com.craisinlord.integratedinventorypets.neoforge.IntegratedInventoryPetsConfig;
import java.util.function.Consumer;
import net.neoforged.bus.api.Event;
import com.inventorypets.config.InventoryPetsConfig;
import com.inventorypets.init.ModDataComponents;
import com.inventorypets.init.ModSoundEvents;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class PetAbilities {
    static final String BLAZE_CHARGE = "integrated_inventory_pets.blaze_charge";
    static final String DECOY = "integrated_inventory_pets.snow_decoy";
    static final String SLIME_DECOY = "integrated_inventory_pets.slime_decoy";
    private static final String CHARGED = "creeper_charged";
    private static final String CHARGE_COOLDOWN = "creeper_charge_cooldown";
    private static final String BLAST_COOLDOWN = "creeper_blast_cooldown";
    private static final String INK_COOLDOWN = "squid_ink_cooldown";
    private static final String DECOY_COOLDOWN = "snow_decoy_cooldown";
    private static final String SOFT_LANDING = "slime_soft_landing";
    private static final String FLING_COOLDOWN = "iron_golem_fling";
    private static final ResourceLocation STEADY = ResourceLocation.fromNamespaceAndPath(IntegratedInventoryPets.MODID, "iron_golem_pet_steady");

    private static final int MAX_BLAZE_CHARGES = 3;
    private static final int BLAZE_RECHARGE_TICKS = 80;
    private static final float BLAZE_CHARGE_DAMAGE = 6.0F;
    private static final float REFLECT_CHANCE = 0.3F;
    private static final float CHARGED_BLAST_POWER = 12.0F;
    private static final int SELF_CHARGE_TICKS = 600;
    private static final int LIGHTNING_CHARGE_TICKS = 1200;
    private static final int SELF_CHARGE_COOLDOWN = 2400;
    private static final int INK_TICKS = 1200;
    private static final int DECOY_TICKS = 160;
    private static final int DECOY_COOLDOWN_TICKS = 900;
    private static final int SLIME_DECOY_TICKS = 120;
    private static final int POUNCE_SPRINT_TICKS = 40;

    private static final Map<UUID, Lock> LOCKS = new HashMap<>();
    private static final Map<UUID, Timed> TIMED = new HashMap<>();
    private static final Set<Integer> FLUNG = new HashSet<>();
    private static Player chargedBlaster;

    private record Lock(UUID forced, UUID avoided, long until) {
    }

    private record Timed(ResourceKey<Level> level, long until, boolean burst) {
    }

    private PetAbilities() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(PetAbilities::onRegisterPayloads);
        IEventBus bus = NeoForge.EVENT_BUS;
        GuardianPets.register(bus);
        GroundPets.register(bus);
        PacManPellet.register(bus);
        SpacePets.register(bus);
        on(bus, EventPriority.HIGHEST, LivingIncomingDamageEvent.class, PetAbilities::onLethalHit);
        on(bus, EventPriority.NORMAL, LivingIncomingDamageEvent.class, PetAbilities::onIncomingDamage);
        on(bus, EventPriority.NORMAL, LivingDamageEvent.Post.class, PetAbilities::onDamageTaken);
        on(bus, EventPriority.NORMAL, LivingKnockBackEvent.class, PetAbilities::onKnockBack);
        on(bus, EventPriority.NORMAL, LivingFallEvent.class, PetAbilities::onFall);
        on(bus, EventPriority.NORMAL, PlayerTickEvent.Post.class, PetAbilities::onPlayerTick);
        on(bus, EventPriority.NORMAL, PlayerInteractEvent.RightClickItem.class, PetAbilities::onRightClickItem);
        on(bus, EventPriority.NORMAL, PlayerInteractEvent.EntityInteract.class, PetAbilities::onEntityInteract);
        on(bus, EventPriority.NORMAL, ProjectileImpactEvent.class, PetAbilities::onProjectileImpact);
        on(bus, EventPriority.NORMAL, EntityStruckByLightningEvent.class, PetAbilities::onLightning);
        on(bus, EventPriority.NORMAL, LivingChangeTargetEvent.class, PetAbilities::onChangeTarget);
        on(bus, EventPriority.NORMAL, LivingDeathEvent.class, PetAbilities::onDeath);
        on(bus, EventPriority.LOW, LivingDropsEvent.class, PetAbilities::onDrops);
        on(bus, EventPriority.NORMAL, ServerTickEvent.Post.class, PetAbilities::onServerTick);
        on(bus, EventPriority.NORMAL, PlayerEvent.StartTracking.class, PetAbilities::onStartTracking);
        on(bus, EventPriority.NORMAL, PlayerEvent.PlayerLoggedOutEvent.class, event -> PetRules.forget(event.getEntity()));
        bus.addListener(ServerStoppedEvent.class, event -> {
            PetRules.clear();
            LOCKS.clear();
            TIMED.clear();
            FLUNG.clear();
            GroundPets.clear();
            PacManPellet.clear();
            GuardianPets.clear();
            SpacePets.clear();
        });
        if (FMLEnvironment.dist.isClient()) {
            PetClient.register(modBus);
        }
    }

    static <T extends Event> void on(IEventBus bus, EventPriority priority, Class<T> type, Consumer<T> handler) {
        bus.addListener(priority, false, type, event -> {
            if (IntegratedInventoryPetsConfig.reworks()) {
                handler.accept(event);
            }
        });
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(PetVisualPayload.TYPE, PetVisualPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> PetVisualPayload.remember(payload)));
    }

    private static boolean playerMelee(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() instanceof Player && source.getDirectEntity() == source.getEntity();
    }

    private static void onLethalHit(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() < player.getHealth()) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        ItemStack slime = Pet.SLIME.stack(player);
        if (slime == null || InventoryPetsConfig.disableSlime.get() || !CheatDeathBridge.ready(player)) return;
        event.setCanceled(true);
        CheatDeathBridge.use(player);
        player.setHealth(player.getMaxHealth());
        ServerLevel level = player.serverLevel();
        if (!InventoryPetsConfig.disableSlimeReviveSound.get()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundEvents.slime_revive.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0F, 0.8F);
        level.sendParticles(ParticleTypes.ITEM_SLIME, player.getX(), player.getY() + 0.5, player.getZ(), 40, 0.6, 0.4, 0.6, 0.1);
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x * 0.5, 1.2, motion.z * 0.5);
        player.hurtMarked = true;
        PetRules.start(player, SOFT_LANDING, 200);
        List<Slime> decoys = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Slime decoy = EntityType.SLIME.create(level);
            if (decoy == null) continue;
            decoy.setSize(1, true);
            double angle = i * Math.PI * 2.0 / 3.0;
            decoy.moveTo(player.getX() + Math.cos(angle) * 1.5, player.getY(), player.getZ() + Math.sin(angle) * 1.5, player.getYRot(), 0.0F);
            decoy.addTag(SLIME_DECOY);
            if (level.addFreshEntity(decoy)) {
                decoys.add(decoy);
                TIMED.put(decoy.getUUID(), new Timed(level.dimension(), level.getGameTime() + SLIME_DECOY_TICKS, false));
            }
        }
        if (!decoys.isEmpty()) {
            List<Mob> mobs = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(12.0),
                    mob -> mob instanceof Enemy && mob.isAlive() && !PetRules.isBoss(mob) && !mob.getTags().contains(SLIME_DECOY));
            for (int i = 0; i < mobs.size(); i++) {
                force(mobs.get(i), decoys.get(i % decoys.size()), SLIME_DECOY_TICKS);
            }
        }
        PetRules.feedCost(player, slime);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        if (direct instanceof SmallFireball fireball && fireball.getTags().contains(BLAZE_CHARGE)) {
            event.setAmount(BLAZE_CHARGE_DAMAGE);
        }
        if (victim instanceof Player player) {
            puffedUp(player, source);
        }
        if (playerMelee(source) && source.getEntity() instanceof Player attacker && attacker != victim) {
            float amount = event.getAmount();
            PetState state = PetRules.state(attacker);
            if (state.sprintTicks >= POUNCE_SPRINT_TICKS && !state.pounced && Pet.CHEETAH.active(attacker)) {
                state.pounced = true;
                amount *= 2.0F;
                ServerLevel level = (ServerLevel) victim.level();
                level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight() * 0.5, victim.getZ(), 20, 0.4, 0.4, 0.4, 0.2);
                level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.8F);
            }
            if (victim.isOnFire() && Pet.BLAZE.active(attacker)) {
                amount *= 1.2F;
            }
            if (Pet.IRON_GOLEM.active(attacker) && attacker.getRandom().nextFloat() < 0.25F && PetRules.ready(victim, FLING_COOLDOWN)) {
                amount += 4.0F;
                PetRules.start(victim, FLING_COOLDOWN, 60);
                if (!PetRules.isBoss(victim)) FLUNG.add(victim.getId());
            }
            event.setAmount(amount);
        }
    }

    private static void puffedUp(Player player, DamageSource source) {
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || attacker != source.getEntity() || attacker == player) return;
        if (source.is(DamageTypes.THORNS) || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION)) return;
        if (!Pet.PUFFERFISH.active(player)) return;
        attacker.hurt(player.damageSources().thorns(player), 1.0F + player.getArmorValue() / 4.0F);
        attacker.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), player);
    }

    private static void onDamageTaken(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (FLUNG.contains(victim.getId())) {
            Vec3 motion = victim.getDeltaMovement();
            victim.setDeltaMovement(motion.x, 0.9, motion.z);
            victim.hurtMarked = true;
        }
        if (victim instanceof ServerPlayer player && player.isAlive() && player.getHealth() < player.getMaxHealth() * 0.5F
                && PetRules.ready(player, INK_COOLDOWN) && Pet.SQUID.active(player)) {
            ink(player);
        }
    }

    private static void ink(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        PetRules.start(player, INK_COOLDOWN, INK_TICKS);
        level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.0, player.getZ(), 120, 2.5, 1.2, 2.5, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SQUID_SQUIRT, SoundSource.PLAYERS, 1.2F, 0.9F);
        long until = level.getGameTime() + 100;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(6.0), Entity::isAlive)) {
            if (!(mob instanceof Enemy) && mob.getTarget() != player) continue;
            mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100), player);
            if (PetRules.isBoss(mob)) continue;
            if (mob.getTarget() == player) mob.setTarget(null);
            LOCKS.put(mob.getUUID(), new Lock(null, player.getUUID(), until));
        }
    }

    private static void onKnockBack(LivingKnockBackEvent event) {
        if (FLUNG.contains(event.getEntity().getId())) event.setCanceled(true);
    }

    private static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (Pet.OCELOT.active(player)) {
            event.setCanceled(true);
            return;
        }
        if (!player.level().isClientSide && PetRules.remaining(player, SOFT_LANDING) > 0L) {
            PetRules.clearTimer(player, SOFT_LANDING);
            event.setCanceled(true);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            if (player.isLocalPlayer()) lavaSwim(player);
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        PetState state = PetRules.state(player);
        if (player.isSprinting()) {
            state.sprintTicks++;
        } else {
            state.sprintTicks = 0;
            state.pounced = false;
        }
        blazeTick(serverPlayer, state);
        int age = player.tickCount;
        if (age % 10 == 0) steady(player);
        if (age % 20 == 0) {
            if (player.isInLava() && Pet.MAGMA_CUBE.active(player)) {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, true, false));
            }
            stopGifts(player);
        }
        if (age % 40 == 0) UltimateWolf.scale(serverPlayer);
        sync(serverPlayer, state);
    }

    private static void lavaSwim(Player player) {
        if (!player.isInLava() || !Pet.MAGMA_CUBE.active(player)) return;
        Vec3 motion = player.getDeltaMovement();
        double x = motion.x * 1.6;
        double z = motion.z * 1.6;
        double speed = Math.sqrt(x * x + z * z);
        if (speed > 0.35) {
            x *= 0.35 / speed;
            z *= 0.35 / speed;
        }
        player.setDeltaMovement(x, motion.y, z);
    }

    private static void steady(Player player) {
        AttributeInstance resistance = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (resistance == null) return;
        boolean active = Pet.IRON_GOLEM.active(player);
        if (active && !resistance.hasModifier(STEADY)) {
            resistance.addTransientModifier(new AttributeModifier(STEADY, 1.0, AttributeModifier.Operation.ADD_VALUE));
        } else if (!active && resistance.hasModifier(STEADY)) {
            resistance.removeModifier(STEADY);
        }
    }

    private static void stopGifts(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if ((Pet.SLIME.is(stack) || Pet.SNOW_GOLEM.is(stack)) && Boolean.TRUE.equals(stack.get(ModDataComponents.GIVE_ITEMS))) {
                stack.set(ModDataComponents.GIVE_ITEMS, false);
            }
        }
    }

    private static void blazeTick(ServerPlayer player, PetState state) {
        if (!Pet.BLAZE.active(player)) {
            state.blazeCharges = -1;
            return;
        }
        if (state.blazeCharges < 0) {
            state.blazeCharges = 0;
            state.blazeRecharge = 0;
        }
        if (state.blazeCharges < MAX_BLAZE_CHARGES && ++state.blazeRecharge >= BLAZE_RECHARGE_TICKS) {
            state.blazeCharges++;
            state.blazeRecharge = 0;
        }
        if (state.blazeFireDelay > 0) {
            state.blazeFireDelay--;
            return;
        }
        if (state.blazeCharges <= 0 || player.tickCount % 5 != 0) return;
        Mob target = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16.0),
                        mob -> mob.isAlive() && mob.getTarget() == player && player.hasLineOfSight(mob))
                .stream().min(Comparator.comparingDouble(mob -> mob.distanceToSqr(player))).orElse(null);
        if (target == null) return;
        Vec3 from = chargeOrigin(player, state.blazeCharges);
        shootCharge(player, from, target.getBoundingBox().getCenter().subtract(from).normalize());
        state.blazeCharges--;
        state.blazeFireDelay = 10;
    }

    private static Vec3 chargeOrigin(Player player, int index) {
        double angle = (player.tickCount * 6.0 + index * 120.0) * Math.PI / 180.0;
        return player.position().add(Math.cos(angle) * 0.9, 1.1, Math.sin(angle) * 0.9);
    }

    private static void shootCharge(ServerPlayer player, Vec3 from, Vec3 direction) {
        ServerLevel level = player.serverLevel();
        SmallFireball fireball = new SmallFireball(level, player, direction);
        fireball.setPos(from.x, from.y, from.z);
        fireball.setDeltaMovement(direction.scale(0.7));
        fireball.addTag(BLAZE_CHARGE);
        level.addFreshEntity(fireball);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    private static void sync(ServerPlayer player, PetState state) {
        boolean charged = PetRules.remaining(player, CHARGED) > 0L && Pet.CREEPER.active(player);
        if (state.blazeCharges == state.sentCharges && charged == state.sentCharged) return;
        state.sentCharges = state.blazeCharges;
        state.sentCharged = charged;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new PetVisualPayload(player.getId(), state.blazeCharges, charged));
    }

    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer watcher) {
            PetState state = PetRules.state(target);
            if (state.sentCharges >= 0 || state.sentCharged) {
                PacketDistributor.sendToPlayer(watcher, new PetVisualPayload(target.getId(), state.sentCharges, state.sentCharged));
            }
        }
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        Pet pet = Pet.of(stack);
        if (pet == null) return;
        boolean client = player.level().isClientSide;
        switch (pet) {
            case BLAZE -> {
                if (InventoryPetsConfig.disableBlaze.get()) return;
                cancel(event);
                if (!client && player instanceof ServerPlayer serverPlayer && Pet.BLAZE.awake(stack)) volley(serverPlayer);
            }
            case CREEPER -> {
                if (InventoryPetsConfig.disableCreeper.get()) return;
                if (player.isShiftKeyDown()) {
                    cancel(event);
                    if (!client && (Pet.CREEPER.awake(stack) || player.isCreative())) selfCharge((ServerPlayer) player);
                } else if (client ? PetVisualPayload.charged(player.getId()) : PetRules.remaining(player, CHARGED) > 0L) {
                    cancel(event);
                    if (!client && (Pet.CREEPER.awake(stack) || player.isCreative())) chargedBlast((ServerPlayer) player, stack);
                }
            }
            case SNOW_GOLEM -> {
                if (InventoryPetsConfig.disableSnowGolem.get()) return;
                cancel(event);
                if (!client && Pet.SNOW_GOLEM.awake(stack)) decoy((ServerPlayer) player);
            }
            case SLIME -> cancel(event);
            default -> {
            }
        }
    }

    static void cancel(PlayerInteractEvent.RightClickItem event) {
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(event.getLevel().isClientSide));
    }

    private static void volley(ServerPlayer player) {
        PetState state = PetRules.state(player);
        if (state.blazeCharges <= 0) return;
        Vec3 look = player.getLookAngle();
        for (int i = state.blazeCharges; i > 0; i--) {
            Vec3 spread = look.add((player.getRandom().nextDouble() - 0.5) * 0.08, (player.getRandom().nextDouble() - 0.5) * 0.08,
                    (player.getRandom().nextDouble() - 0.5) * 0.08).normalize();
            shootCharge(player, chargeOrigin(player, i), spread);
        }
        state.blazeCharges = 0;
        state.blazeRecharge = 0;
        state.blazeFireDelay = 10;
    }

    private static void selfCharge(ServerPlayer player) {
        long left = PetRules.remaining(player, CHARGE_COOLDOWN);
        if (left > 0L) {
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.pet.recharging", (left + 19L) / 20L), true);
            return;
        }
        charge(player, SELF_CHARGE_TICKS);
        PetRules.start(player, CHARGE_COOLDOWN, SELF_CHARGE_COOLDOWN);
    }

    private static void charge(ServerPlayer player, int ticks) {
        if (PetRules.remaining(player, CHARGED) < ticks) PetRules.start(player, CHARGED, ticks);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CREEPER_PRIMED, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.5, 0.9, 0.5, 0.2);
    }

    private static void chargedBlast(ServerPlayer player, ItemStack stack) {
        if (InventoryPetsConfig.disableCreeperExplosion.get() || !PetRules.ready(player, BLAST_COOLDOWN)) return;
        ServerLevel level = player.serverLevel();
        Level.ExplosionInteraction mode = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE;
        PetRules.start(player, BLAST_COOLDOWN, 20);
        chargedBlaster = player;
        try {
            level.explode(player, player.getX(), player.getY(), player.getZ(), CHARGED_BLAST_POWER, mode);
        } finally {
            chargedBlaster = null;
        }
        PetRules.clearTimer(player, CHARGED);
        PetRules.feedCost(player, stack);
    }

    private static void onLightning(EntityStruckByLightningEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Pet.CREEPER.active(player)
                && PetRules.remaining(player, CHARGED) < LIGHTNING_CHARGE_TICKS - 20) {
            charge(player, LIGHTNING_CHARGE_TICKS);
        }
    }

    private static void decoy(ServerPlayer player) {
        long left = PetRules.remaining(player, DECOY_COOLDOWN);
        if (left > 0L) {
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.pet.recharging", (left + 19L) / 20L), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(8.0)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 spot;
        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
            spot = Vec3.atBottomCenterOf(pos);
        } else {
            Vec3 ahead = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(2.5);
            spot = player.position().add(ahead);
        }
        SnowGolem golem = EntityType.SNOW_GOLEM.create(level);
        if (golem == null) return;
        golem.moveTo(spot.x, spot.y, spot.z, player.getYRot() + 180.0F, 0.0F);
        golem.addTag(DECOY);
        if (!level.addFreshEntity(golem)) return;
        PetRules.start(player, DECOY_COOLDOWN, DECOY_COOLDOWN_TICKS);
        TIMED.put(golem.getUUID(), new Timed(level.dimension(), level.getGameTime() + DECOY_TICKS, true));
        level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.SNOW_GOLEM_AMBIENT, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, spot.x, spot.y + 1.0, spot.z, 30, 0.5, 0.8, 0.5, 0.05);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, golem.getBoundingBox().inflate(16.0),
                mob -> mob instanceof Enemy && mob.isAlive() && !PetRules.isBoss(mob))) {
            force(mob, golem, DECOY_TICKS);
        }
    }

    static void force(Mob mob, LivingEntity target, int ticks) {
        LOCKS.put(mob.getUUID(), new Lock(target.getUUID(), null, mob.level().getGameTime() + ticks));
        mob.setTarget(target);
    }

    private static void burst(ServerLevel level, Entity golem) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, golem.getX(), golem.getY() + 1.0, golem.getZ(), 80, 2.0, 1.0, 2.0, 0.1);
        level.sendParticles(ParticleTypes.ITEM_SNOWBALL, golem.getX(), golem.getY() + 1.0, golem.getZ(), 40, 1.0, 0.6, 1.0, 0.2);
        level.playSound(null, golem.getX(), golem.getY(), golem.getZ(), SoundEvents.POWDER_SNOW_BREAK, SoundSource.PLAYERS, 1.5F, 0.8F);
        level.playSound(null, golem.getX(), golem.getY(), golem.getZ(), SoundEvents.SNOW_GOLEM_DEATH, SoundSource.PLAYERS, 1.0F, 1.0F);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, golem.getBoundingBox().inflate(4.0),
                entity -> entity instanceof Enemy && entity.isAlive())) {
            entity.setTicksFrozen(Math.max(entity.getTicksFrozen(), entity.getTicksRequiredToFreeze() + 280));
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 1));
        }
    }

    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget().getTags().contains(DECOY)) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        }
    }

    private static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide) return;
        HitResult hit = event.getRayTraceResult();
        if (hit.getType() == HitResult.Type.BLOCK && projectile.getTags().contains(BLAZE_CHARGE)) {
            event.setCanceled(true);
            projectile.discard();
            return;
        }
        if (!(hit instanceof EntityHitResult entityHit)) return;
        Entity target = entityHit.getEntity();
        if (projectile instanceof Snowball && projectile.getOwner() != null && projectile.getOwner().getTags().contains(DECOY)
                && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        }
        if (target instanceof ServerPlayer player && projectile.getOwner() != player && Pet.GHAST.active(player)) {
            boolean fireball = projectile instanceof AbstractHurtingProjectile;
            if (fireball || player.getRandom().nextFloat() < REFLECT_CHANCE) {
                event.setCanceled(true);
                reflect(player, projectile);
            }
        }
    }

    private static void reflect(ServerPlayer player, Projectile projectile) {
        Entity shooter = projectile.getOwner();
        Vec3 center = player.getBoundingBox().getCenter();
        Vec3 direction;
        if (shooter != null && shooter.isAlive() && shooter.level() == player.level() && shooter.distanceToSqr(player) < 4096.0) {
            direction = shooter.getBoundingBox().getCenter().subtract(center).normalize();
        } else {
            Vec3 motion = projectile.getDeltaMovement();
            direction = motion.lengthSqr() > 1.0E-6 ? motion.normalize().scale(-1.0) : player.getLookAngle();
        }
        double speed = Math.max(projectile.getDeltaMovement().length(), 1.2);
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
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 0.5F, 1.6F);
    }

    private static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        Lock lock = LOCKS.get(entity.getUUID());
        if (lock == null) return;
        if (entity.level().getGameTime() > lock.until()) {
            LOCKS.remove(entity.getUUID());
            return;
        }
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (lock.forced() != null) {
            Entity forced = ((ServerLevel) entity.level()).getEntity(lock.forced());
            if (forced instanceof LivingEntity living && living.isAlive()) {
                if (next != living) event.setNewAboutToBeSetTarget(living);
            } else {
                LOCKS.remove(entity.getUUID());
            }
        } else if (lock.avoided() != null && next != null && lock.avoided().equals(next.getUUID())) {
            event.setCanceled(true);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level() instanceof ServerLevel level && entity.getTags().contains(DECOY) && TIMED.remove(entity.getUUID()) != null) {
            burst(level, entity);
        }
    }

    private static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.getTags().contains(DECOY) || dead.getTags().contains(SLIME_DECOY)) {
            event.setCanceled(true);
            return;
        }
        Player blaster = chargedBlaster;
        if (blaster == null || event.getSource().getEntity() != blaster || !event.getSource().is(DamageTypeTags.IS_EXPLOSION)) return;
        if (dead instanceof Player || PetRules.isBoss(dead)) return;
        ItemStack head = headFor(dead);
        if (!head.isEmpty()) {
            event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), head));
            return;
        }
        for (ItemEntity drop : new ArrayList<>(event.getDrops())) {
            event.getDrops().add(new ItemEntity(dead.level(), drop.getX(), drop.getY(), drop.getZ(), drop.getItem().copy()));
        }
    }

    private static ItemStack headFor(LivingEntity entity) {
        if (entity instanceof WitherSkeleton) return new ItemStack(Items.WITHER_SKELETON_SKULL);
        if (entity instanceof AbstractSkeleton) return new ItemStack(Items.SKELETON_SKULL);
        if (entity instanceof Zombie) return new ItemStack(Items.ZOMBIE_HEAD);
        if (entity instanceof Creeper) return new ItemStack(Items.CREEPER_HEAD);
        if (entity instanceof AbstractPiglin) return new ItemStack(Items.PIGLIN_HEAD);
        if (entity instanceof EnderDragon) return new ItemStack(Items.DRAGON_HEAD);
        return ItemStack.EMPTY;
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        FLUNG.clear();
        MinecraftServer server = event.getServer();
        Iterator<Map.Entry<UUID, Timed>> timed = TIMED.entrySet().iterator();
        while (timed.hasNext()) {
            Map.Entry<UUID, Timed> entry = timed.next();
            ServerLevel level = server.getLevel(entry.getValue().level());
            Entity entity = level == null ? null : level.getEntity(entry.getKey());
            if (entity == null || !entity.isAlive()) {
                timed.remove();
                continue;
            }
            if (level.getGameTime() < entry.getValue().until()) continue;
            timed.remove();
            if (entry.getValue().burst()) burst(level, entity);
            entity.discard();
        }
        if (server.getTickCount() % 200 == 0) {
            long now = server.overworld().getGameTime();
            LOCKS.values().removeIf(lock -> now > lock.until());
        }
    }
}
