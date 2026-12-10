package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.neoforge.compat.WaystoneCompat;
import com.craisinlord.integratedinventorypets.neoforge.registry.IntegratedInventoryPetsNeoforgeItems;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class NewPetEvents {
    private NewPetEvents() {
    }

    public static void registerMod(IEventBus modBus) {
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> {
            event.registrar("1").optional().playToClient(SonarPayload.TYPE,
                SonarPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> SonarPayload.remember(payload)));
            event.registrar("1").optional().playToClient(TremorzillaBeamPayload.TYPE, TremorzillaBeamPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> TremorzillaBeamPayload.remember(payload, context.player().level().getGameTime())));
        });
    }

    public static void register(IEventBus bus) {
        bus.addListener(ServerTickEvent.Post.class, event -> StarLeaves.tickAll());
        bus.addListener(ServerTickEvent.Post.class, event -> TremorzillaPetItem.tickAll(event.getServer()));
        bus.addListener(ServerTickEvent.Post.class, event -> NightmarePetItem.tickAll(event.getServer()));
        bus.addListener(ServerTickEvent.Post.class, event -> LuxtructosaurusPetItem.tickAll(event.getServer()));
        bus.addListener(ServerTickEvent.Post.class, event -> AlienPetItem.tickAll(event.getServer()));
        bus.addListener(ServerTickEvent.Post.class, event -> TornadoPetItem.tickAll(event.getServer()));
        bus.addListener(ServerTickEvent.Post.class, event -> GregPetItem.tickAll(event.getServer()));
        bus.addListener(LivingDropsEvent.class, NewPetEvents::onDrops);
        bus.addListener(FinalizeSpawnEvent.class, event -> EasterBunnyPetItem.markSpawner(event.getEntity(), event.getSpawnType()));
        bus.addListener(LivingKnockBackEvent.class, NewPetEvents::onKnockBack);
        bus.addListener(BlockEvent.BreakEvent.class, NewPetEvents::onBreak);
        if (OptionalMods.hasWaystones()) {
            WaystoneCompat.registerFreeTravel(player -> IntegratedInventoryPetsNeoforgeItems.PET_WAYSTONE.get().hasActivePet(player));
        }
        bus.addListener(EntityMobGriefingEvent.class, NewPetEvents::onGrief);
        bus.addListener(ServerStoppingEvent.class, event -> {
            StarLeaves.clear();
            FaqConverts.clear();
            TremorzillaPetItem.clear();
            NightmarePetItem.clear();
            LuxtructosaurusPetItem.clear();
            AlienPetItem.clear();
            TornadoPetItem.clear();
            GregPetItem.clear();
        });
        bus.addListener(LivingChangeTargetEvent.class, NewPetEvents::onChangeTarget);
        bus.addListener(EventPriority.HIGH, false, LivingIncomingDamageEvent.class, NewPetEvents::onShell);
        bus.addListener(EventPriority.NORMAL, false, LivingIncomingDamageEvent.class, NewPetEvents::onDamage);
        bus.addListener(LivingFallEvent.class, NewPetEvents::onFall);
        bus.addListener(MobEffectEvent.Applicable.class, NewPetEvents::onEffect);
        bus.addListener(ServerTickEvent.Post.class, event -> FaqConverts.tickAll());
        bus.addListener(LivingChangeTargetEvent.class, FaqConverts::onChangeTarget);
        bus.addListener(EventPriority.HIGH, false, LivingIncomingDamageEvent.class, FaqConverts::onIncomingDamage);
        bus.addListener(NewPetEvents::onEntityJoin);
        bus.addListener(EventPriority.HIGH, false, ProjectileImpactEvent.class, NewPetEvents::onProjectileImpact);
        bus.addListener(EventPriority.LOW, false, LivingIncomingDamageEvent.class, NewPetEvents::onLethalHit);
        bus.addListener(NewPetEvents::onTravel);
        bus.addListener(NewPetEvents::onPlayerTick);
    }

    private static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof net.minecraft.world.entity.Display.ItemDisplay display
            && display.getTags().contains("integrated_inventory_pets_greg_wrench")) {
            event.setCanceled(true);
            return;
        }
        if (event.loadedFromDisk() && StarLeaves.isLeftover(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (!event.getLevel().isClientSide()) {
            StarLeaves.onLoaded(event.getEntity());
            FaqConverts.onLoaded(event.getEntity());
        }
    }

    private static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide() || !(event.getRayTraceResult() instanceof EntityHitResult hit)
            || !(hit.getEntity() instanceof ServerPlayer player) || projectile.getOwner() == player) {
            return;
        }
        if (MagnetPetItem.deflecting(player)) {
            event.setCanceled(true);
            MagnetPetItem.deflect(player, projectile);
            return;
        }
        if (IntegratedInventoryPetsNeoforgeItems.PET_MUSSEL.get().hasActivePet(player)) {
            event.setCanceled(true);
            MusselPetItem.bounce(player, projectile);
        }
    }

    private static void onShell(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && MusselPetItem.isProjectile(event.getSource())
            && IntegratedInventoryPetsNeoforgeItems.PET_MUSSEL.get().hasActivePet(player)) {
            event.setCanceled(true);
        }
    }

    private static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (victim.level().isClientSide()) {
            return;
        }
        if (victim instanceof Player player) {
            if (LuxtructosaurusPetItem.isPetTephra(source.getDirectEntity())) {
                event.setCanceled(true);
                return;
            }
            if (source.is(DamageTypes.LIGHTNING_BOLT) && IntegratedInventoryPetsNeoforgeItems.PET_TORNADO.get().hasActivePet(player)) {
                event.setCanceled(true);
                return;
            }
            boolean kaiju = IntegratedInventoryPetsNeoforgeItems.PET_TREMORZILLA.get().hasActivePet(player);
            if (kaiju && TremorzillaPetItem.shrugsOff(source)) {
                event.setCanceled(true);
                return;
            }
            if (source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker && attacker != player
                && IntegratedInventoryPetsNeoforgeItems.PET_ALIEN.get().hasActivePet(player)) {
                AlienPetItem.acid(attacker);
            }
            if (player instanceof ServerPlayer serverPlayer && IntegratedInventoryPetsNeoforgeItems.PET_CARAMEL_CUBE.get().hasActivePet(player)) {
                CaramelCubePetItem.stick(serverPlayer.serverLevel(), source);
            }
            float taken = IntegratedInventoryPetsNeoforgeItems.PET_RAYCAT.get().absorb(player, event.getAmount());
            if (kaiju) {
                taken *= TremorzillaPetItem.HIDE;
                TremorzillaPetItem.recharge(player, taken);
            }
            event.setAmount(taken);
            return;
        }
        float amount = event.getAmount();
        if (LuxtructosaurusPetItem.isPetTephra(source.getDirectEntity())) {
            amount = LuxtructosaurusPetItem.tephraDamage(victim, amount);
        }
        if (PetMarks.marked(victim, TremorsaurusPetItem.STUNNED)) {
            amount *= TremorsaurusPetItem.STUN_DAMAGE_BONUS;
        }
        if (source.getEntity() instanceof Player attacker) {
            if (PetMarks.markedBy(victim, DarknessPetItem.BLINDED, attacker)) {
                amount *= DarknessPetItem.BLIND_DAMAGE_BONUS;
            }
            if (PetMarks.markedBy(victim, VesperPetItem.MARKED, attacker)) {
                amount *= VesperPetItem.MARK_DAMAGE_BONUS;
            }
            if (IntegratedInventoryPetsNeoforgeItems.PET_NIGHTMARE.get().hasActivePet(attacker)) {
                amount *= NightmarePetItem.lastStand(attacker);
                if (source.getDirectEntity() == attacker && PetMarks.marked(attacker, NightmarePetItem.AMBUSH)
                    && victim.level() instanceof ServerLevel serverLevel) {
                    amount *= NightmarePetItem.BITE_BONUS;
                    NightmarePetItem.bite(serverLevel, attacker, victim);
                }
            }
            if (victim.isOnFire() && IntegratedInventoryPetsNeoforgeItems.PET_LUXTRUCTOSAURUS.get().hasActivePet(attacker)) {
                amount *= LuxtructosaurusPetItem.SCORCH_BONUS;
            }
        }
        if (amount != event.getAmount()) {
            event.setAmount(amount);
        }
    }

    private static void onGrief(EntityMobGriefingEvent event) {
        if (LuxtructosaurusPetItem.isPetTephra(event.getEntity())) {
            event.setCanGrief(false);
        }
    }

    private static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (IntegratedInventoryPetsNeoforgeItems.PET_TREMORSAURUS.get().hasActivePet(player)) {
            if (player instanceof ServerPlayer serverPlayer) {
                TremorsaurusPetItem.stomp(serverPlayer, event.getDistance());
            }
            event.setCanceled(true);
            return;
        }
        if (RainbowAntPetItem.inInfinity(player.level()) && IntegratedInventoryPetsNeoforgeItems.PET_RAINBOW_ANT.get().hasActivePet(player)) {
            event.setCanceled(true);
            return;
        }
        if (IntegratedInventoryPetsNeoforgeItems.PET_ALIEN.get().hasActivePet(player)) {
            event.setCanceled(true);
        }
    }

    private static void onEffect(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Holder<MobEffect> effect = event.getEffectInstance().getEffect();
        if ((effect.is(MobEffects.BLINDNESS) || effect.is(MobEffects.DARKNESS))
            && IntegratedInventoryPetsNeoforgeItems.PET_VESPER.get().hasActivePet(player)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            return;
        }
        if (NightmarePetItem.isDread(effect) && IntegratedInventoryPetsNeoforgeItems.PET_NIGHTMARE.get().hasActivePet(player)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            return;
        }
        if (effect.is(CavesAssets.id("irradiated")) && (IntegratedInventoryPetsNeoforgeItems.PET_RAYCAT.get().hasActivePet(player)
            || IntegratedInventoryPetsNeoforgeItems.PET_TREMORZILLA.get().hasActivePet(player))) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            return;
        }
        if (event.getEffectSource() == null && effect.value().getCategory() == MobEffectCategory.HARMFUL
            && RainbowAntPetItem.inInfinity(player.level()) && IntegratedInventoryPetsNeoforgeItems.PET_RAINBOW_ANT.get().hasActivePet(player)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    private static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getNewAboutToBeSetTarget() instanceof Player player) || event.getEntity().level().isClientSide()) {
            return;
        }
        IntegratedInventoryPetsNeoforgeItems.PET_DEEP_ONE.get().onChangeTarget(event);
        if (event.getNewAboutToBeSetTarget() == player && PetMarks.markedBy(event.getEntity(), NightmarePetItem.FEARED, player)) {
            event.setNewAboutToBeSetTarget(null);
            return;
        }
        if (event.getNewAboutToBeSetTarget() == player && IntegratedInventoryPetsNeoforgeItems.PET_DARKNESS.get().hasActivePet(player)
            && DarknessPetItem.hidden(event.getEntity(), player)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    private static void onLethalHit(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
            && IntegratedInventoryPetsNeoforgeItems.PET_MONOLITH.get().trySave(player, event.getSource(), event.getAmount())) {
            event.setCanceled(true);
        }
    }

    private static void onTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && IntegratedInventoryPetsNeoforgeItems.PET_DIMENSIONAL_DOOR.get().isAvailable()
            && DimensionalDoorPetItem.redirectExit(player, event.getDimension())) {
            event.setCanceled(true);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && IntegratedInventoryPetsNeoforgeItems.PET_DIMENSIONAL_DOOR.get().isAvailable()) {
            DimensionalDoorPetItem.tickPlayer(player);
        }
        if (event.getEntity() instanceof ServerPlayer player && IntegratedInventoryPetsNeoforgeItems.PET_RAINBOW_ANT.get().isAvailable()) {
            RainbowAntPetItem.tickPlayer(player);
        }
    }

    private static void onDrops(LivingDropsEvent event) {
        if (event.getSource().getEntity() instanceof Player player && event.getEntity().level() instanceof ServerLevel level
            && IntegratedInventoryPetsNeoforgeItems.PET_EASTER_BUNNY.get().hasActivePet(player)) {
            ItemEntity egg = EasterBunnyPetItem.hunt(level, event.getEntity());
            if (egg != null) {
                event.getDrops().add(egg);
            }
        }
    }

    private static void onKnockBack(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof Player player && IntegratedInventoryPetsNeoforgeItems.PET_TREMORZILLA.get().hasActivePet(player)) {
            event.setCanceled(true);
        }
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (OptionalMods.hasWaystones() && event.getLevel() instanceof ServerLevel level
            && WaystonePetItem.protectedFrom(level, event.getPos(), event.getPlayer())) {
            event.setCanceled(true);
        }
    }
}
