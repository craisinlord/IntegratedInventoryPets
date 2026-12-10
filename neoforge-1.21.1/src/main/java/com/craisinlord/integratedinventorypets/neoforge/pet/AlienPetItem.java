package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.compat.gigeresque.GigeresqueEntities;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class AlienPetItem extends SkillPetItem {
    private static final String G = OptionalMods.GIGERESQUE;
    private static final String FACEHUGGER = "alien_facehugger";
    private static final int COOLDOWN = 600;
    private static final double RANGE = 16.0;
    private static final int CHASE_TICKS = 140;
    private static final int LATCH_TICKS = 60;
    private static final int GESTATION_TICKS = 160;
    private static final float BURST_FLAT = 25.0F;
    private static final float BURST_SHARE = 0.4F;
    private static final float BOSS_FLAT = 30.0F;
    private static final Map<UUID, Host> HOSTS = new HashMap<>();

    private static final class Host {
        private final ServerLevel level;
        private final UUID owner;
        private final long start;
        private final UUID hugger;
        private long latchedAt = -1L;
        private long implantedAt = -1L;

        private Host(ServerLevel level, UUID owner, long start, UUID hugger) {
            this.level = level;
            this.owner = owner;
            this.start = start;
            this.hugger = hugger;
        }
    }

    public AlienPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/alien", foodSource, 1);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasGigeresque();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.gigeresque";
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, FACEHUGGER)) {
            return false;
        }
        LivingEntity target = PetTargets.aim(level, player, RANGE,
            entity -> !(entity instanceof Player) && PetTargets.hittable(entity, player) && !HOSTS.containsKey(entity.getUUID())
                && !GigeresqueEntities.isPetAlien(entity));
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.alien.no_target"), true);
            return false;
        }
        UUID hugger = GigeresqueEntities.facehugger(level, player, target);
        if (hugger == null) {
            return false;
        }
        HOSTS.put(target.getUUID(), new Host(level, player.getUUID(), level.getGameTime(), hugger));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModAssets.sound(G, "hugger_ambient", SoundEvents.SPIDER_AMBIENT),
            SoundSource.PLAYERS, 1.0F, 1.2F);
        cooldown(player, FACEHUGGER, COOLDOWN);
        return true;
    }

    public static void acid(LivingEntity attacker) {
        Holder<MobEffect> acid = ModAssets.effect(G, "acid");
        if (acid != null) {
            attacker.addEffect(new MobEffectInstance(acid, 80, 2));
        }
        if (attacker.level() instanceof ServerLevel level) {
            level.sendParticles(ModAssets.particle(G, "acid", ParticleTypes.ITEM_SLIME), attacker.getX(), attacker.getY(0.5), attacker.getZ(), 8,
                attacker.getBbWidth() * 0.4, attacker.getBbHeight() * 0.3, attacker.getBbWidth() * 0.4, 0.0);
        }
    }

    private static ParticleOptions blood() {
        return ModAssets.particle(G, "blood", ParticleTypes.DAMAGE_INDICATOR);
    }

    public static void tickAll(MinecraftServer server) {
        if (HOSTS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Host>> hosts = HOSTS.entrySet().iterator();
        while (hosts.hasNext()) {
            Map.Entry<UUID, Host> entry = hosts.next();
            if (tickHost(server, entry.getKey(), entry.getValue())) {
                hosts.remove();
            }
        }
    }

    private static boolean tickHost(MinecraftServer server, UUID id, Host host) {
        ServerLevel level = host.level;
        long now = level.getGameTime();
        Entity hugger = level.getEntity(host.hugger);
        if (!(level.getEntity(id) instanceof LivingEntity target) || !target.isAlive()) {
            discard(hugger);
            return true;
        }
        ServerPlayer owner = server.getPlayerList().getPlayer(host.owner);
        if (host.implantedAt < 0L) {
            if (host.latchedAt < 0L) {
                if (GigeresqueEntities.latched(hugger, target)) {
                    host.latchedAt = now;
                    level.playSound(null, target.getX(), target.getY(), target.getZ(), ModAssets.sound(G, "hugger_hurt", SoundEvents.SPIDER_HURT),
                        SoundSource.PLAYERS, 1.0F, 1.0F);
                } else if (hugger == null || now - host.start > CHASE_TICKS) {
                    discard(hugger);
                    return true;
                }
                return false;
            }
            stun(target);
            if (now - host.latchedAt < LATCH_TICKS) {
                return false;
            }
            discard(hugger);
            target.removeEffect(MobEffects.BLINDNESS);
            if (PetRules.isBoss(target)) {
                if (owner != null) {
                    target.invulnerableTime = 0;
                    target.hurt(level.damageSources().indirectMagic(owner, owner), BOSS_FLAT);
                }
                return true;
            }
            implant(level, target);
            host.implantedAt = now;
            return false;
        }
        if (now - host.implantedAt < GESTATION_TICKS) {
            if (now % 20 == 0) {
                level.sendParticles(blood(), target.getX(), target.getY(0.6), target.getZ(), 2, target.getBbWidth() * 0.2, 0.1,
                    target.getBbWidth() * 0.2, 0.0);
            }
            return false;
        }
        burst(level, target, owner);
        return true;
    }

    private static void stun(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 9, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
        if (target instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }

    private static void implant(ServerLevel level, LivingEntity target) {
        Holder<MobEffect> trauma = ModAssets.effect(G, "trauma");
        Holder<MobEffect> impregnation = ModAssets.effect(G, "impregnation");
        if (trauma != null) {
            target.addEffect(new MobEffectInstance(trauma, GESTATION_TICKS + 240, 0, false, false));
            if (impregnation != null) {
                target.addEffect(new MobEffectInstance(impregnation, GESTATION_TICKS + 200, 0, false, true));
            }
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModAssets.sound(G, "hugger_implant", SoundEvents.SLIME_SQUISH),
            SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void clearEmbryo(LivingEntity target) {
        Holder<MobEffect> impregnation = ModAssets.effect(G, "impregnation");
        Holder<MobEffect> trauma = ModAssets.effect(G, "trauma");
        if (impregnation != null) {
            target.removeEffect(impregnation);
        }
        if (trauma != null) {
            target.removeEffect(trauma);
        }
    }

    private static void burst(ServerLevel level, LivingEntity target, ServerPlayer owner) {
        clearEmbryo(target);
        Vec3 chest = new Vec3(target.getX(), target.getY(0.6), target.getZ());
        level.sendParticles(blood(), chest.x, chest.y, chest.z, 30, target.getBbWidth() * 0.3, target.getBbHeight() * 0.2,
            target.getBbWidth() * 0.3, 0.1);
        level.playSound(null, chest.x, chest.y, chest.z, ModAssets.sound(G, "chestbursting", SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH),
            SoundSource.PLAYERS, 2.0F, 1.0F);
        if (owner == null) {
            return;
        }
        target.invulnerableTime = 0;
        target.hurt(ModAssets.damage(level, G, "chestburst", null, owner, level.damageSources().indirectMagic(owner, owner)),
            BURST_FLAT + target.getMaxHealth() * BURST_SHARE);
        if (!target.isAlive()) {
            GigeresqueEntities.chestburster(level, chest, owner, blood());
        }
    }

    private static void discard(Entity hugger) {
        if (hugger != null && hugger.isAlive()) {
            hugger.stopRiding();
            hugger.discard();
        }
    }

    public static void clear() {
        for (Map.Entry<UUID, Host> entry : HOSTS.entrySet()) {
            Host host = entry.getValue();
            if (host.implantedAt >= 0L && host.level.getEntity(entry.getKey()) instanceof LivingEntity target) {
                clearEmbryo(target);
            }
            discard(host.level.getEntity(host.hugger));
        }
        HOSTS.clear();
    }
}
