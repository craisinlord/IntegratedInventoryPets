package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.compat.NightmareCompat;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class NightmarePetItem extends SkillPetItem {
    public static final String AMBUSH = "nightmare_ambush";
    public static final String FEARED = "nightmare_feared";
    private static final String AMBUSH_COOLDOWN_KEY = "nightmare_ambush_cooldown";
    private static final String ROAR = "nightmare_roar";
    private static final int AMBUSH_COOLDOWN = 400;
    private static final int ROAR_COOLDOWN = 900;
    private static final int AMBUSH_WINDOW = 60;
    private static final int PORTAL_TICKS = 30;
    private static final int FEAR_TICKS = 160;
    private static final int BOSS_FEAR_TICKS = 40;
    private static final int DREAD_TICKS = 160;
    private static final double AMBUSH_RANGE = 32.0;
    private static final double ROAR_RANGE = 16.0;
    public static final float BITE_BONUS = 2.0F;
    private static final ResourceLocation DREAD = ResourceLocation.fromNamespaceAndPath(OptionalMods.ANTARCHY, "dread");
    private static final Map<Mob, Fear> FEARS = new HashMap<>();

    private record Fear(UUID player, long until) {
    }

    public NightmarePetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/nightmare", foodSource, 2);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasAntarchy();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.antarchy_only";
    }

    public static boolean isDread(Holder<MobEffect> effect) {
        return effect.is(DREAD);
    }

    public static float lastStand(Player player) {
        float max = player.getMaxHealth();
        if (max <= 2.0F) {
            return 1.0F;
        }
        return 1.0F + Mth.clamp((max - player.getHealth()) / (max - 2.0F), 0.0F, 1.0F);
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        return sneaking ? roar(level, player) : ambush(level, player);
    }

    private boolean ambush(ServerLevel level, ServerPlayer player) {
        if (!ready(player, AMBUSH_COOLDOWN_KEY)) {
            return false;
        }
        LivingEntity target = PetTargets.aim(level, player, AMBUSH_RANGE, entity -> !(entity instanceof Player) && PetTargets.hittable(entity, player));
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.nightmare.no_target"), true);
            return false;
        }
        Optional<Vec3> landing = landing(level, player, target);
        if (landing.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.nightmare.no_room"), true);
            return false;
        }
        Vec3 to = landing.get();
        Vec3 face = target.position().subtract(to);
        float yaw = (float) (Mth.atan2(face.z, face.x) * Mth.RAD_TO_DEG) - 90.0F;
        NightmareCompat.portal(level, player.position(), player.getYRot(), PORTAL_TICKS);
        NightmareCompat.portal(level, to, yaw, PORTAL_TICKS);
        player.teleportTo(level, to.x, to.y, to.z, yaw, 10.0F);
        player.resetFallDistance();
        PetMarks.mark(player, AMBUSH, player.getUUID(), AMBUSH_WINDOW);
        level.playSound(null, to.x, to.y, to.z, sound("nightmare_flap", SoundEvents.PHANTOM_FLAP), SoundSource.PLAYERS, 1.0F, 1.0F);
        cooldown(player, AMBUSH_COOLDOWN_KEY, AMBUSH_COOLDOWN);
        return true;
    }

    private static Optional<Vec3> landing(ServerLevel level, Player player, LivingEntity target) {
        Vec3 behind = target.getLookAngle().multiply(-1.0, 0.0, -1.0);
        if (behind.lengthSqr() < 1.0E-4) {
            behind = target.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
        }
        behind = behind.normalize();
        double distance = target.getBbWidth() * 0.5 + player.getBbWidth() * 0.5 + 0.6;
        for (int step = 0; step < 8; step++) {
            double angle = (step % 2 == 0 ? 1 : -1) * ((step + 1) / 2) * 45.0;
            Vec3 direction = behind.yRot((float) Math.toRadians(angle));
            Vec3 base = target.position().add(direction.scale(distance));
            for (int dy = 0; dy <= 2; dy++) {
                for (int sign : new int[]{1, -1}) {
                    Vec3 spot = base.add(0.0, dy * sign, 0.0);
                    if (level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(spot))
                        && !level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(spot.subtract(0.0, 0.5, 0.0)))) {
                        return Optional.of(spot);
                    }
                    if (dy == 0) {
                        break;
                    }
                }
            }
        }
        return Optional.empty();
    }

    public static void bite(ServerLevel level, Player attacker, LivingEntity victim) {
        PetMarks.clear(attacker, AMBUSH);
        NightmareCompat.bite(level, victim);
    }

    private boolean roar(ServerLevel level, ServerPlayer player) {
        if (!ready(player, ROAR)) {
            return false;
        }
        long now = level.getGameTime();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ROAR_RANGE),
            candidate -> candidate != player && PetTargets.hittable(candidate, player) && candidate.distanceTo(player) <= ROAR_RANGE)) {
            if (target instanceof Player other) {
                BuiltInRegistries.MOB_EFFECT.getHolder(DREAD)
                    .ifPresent(dread -> other.addEffect(new MobEffectInstance(dread, DREAD_TICKS, 0), player));
                continue;
            }
            int ticks = PetRules.isBoss(target) ? BOSS_FEAR_TICKS : FEAR_TICKS;
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, FEAR_TICKS, 0, false, true, true), player);
            if (target instanceof Mob mob) {
                mob.setTarget(null);
                PetMarks.mark(mob, FEARED, player.getUUID(), ticks);
                FEARS.put(mob, new Fear(player.getUUID(), now + ticks));
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound("nightmare_roar", SoundEvents.RAVAGER_ROAR), SoundSource.PLAYERS, 2.0F, 1.0F);
        cooldown(player, ROAR, ROAR_COOLDOWN);
        return true;
    }

    public static void tickAll(MinecraftServer server) {
        if (FEARS.isEmpty() || server.getTickCount() % 5 != 0) {
            return;
        }
        Iterator<Map.Entry<Mob, Fear>> iterator = FEARS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Mob, Fear> entry = iterator.next();
            Mob mob = entry.getKey();
            Fear fear = entry.getValue();
            if (mob.isRemoved() || !mob.isAlive() || mob.level().getGameTime() >= fear.until) {
                iterator.remove();
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(fear.player);
            if (player == null || player.level() != mob.level()) {
                iterator.remove();
                continue;
            }
            mob.setTarget(null);
            if (mob instanceof PathfinderMob pathfinder) {
                Vec3 away = DefaultRandomPos.getPosAway(pathfinder, 16, 7, player.position());
                if (away != null) {
                    pathfinder.getNavigation().moveTo(away.x, away.y, away.z, 1.5);
                }
            } else {
                Vec3 push = mob.position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize().scale(0.3);
                mob.setDeltaMovement(mob.getDeltaMovement().add(push));
            }
        }
    }

    public static void clear() {
        FEARS.clear();
    }

    private static SoundEvent sound(String name, SoundEvent fallback) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath(OptionalMods.ANTARCHY, name));
        return event != null ? event : fallback;
    }
}
