package com.craisinlord.integratedinventorypets.neoforge.rework;

import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules.Pet;
import com.inventorypets.init.ModSoundEvents;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

final class PacManPellet {
    private static final String COOLDOWN = "power_pellet_cooldown";
    private static final String TEAM = "iip_frightened";
    private static final int PELLET_TICKS = 160;
    private static final int COOLDOWN_TICKS = 900;
    private static final double RANGE = 16.0;
    private static final float DAMAGE_MULTIPLIER = 2.0F;
    private static final Map<UUID, Fright> FRIGHTENED = new HashMap<>();
    private static final Map<UUID, Integer> CHAINS = new HashMap<>();

    private record Fright(UUID owner, ResourceKey<Level> level, long until) {
    }

    private PacManPellet() {
    }

    static void register(IEventBus bus) {
        PetAbilities.on(bus, EventPriority.NORMAL, PlayerInteractEvent.RightClickItem.class, PacManPellet::onRightClickItem);
        PetAbilities.on(bus, EventPriority.NORMAL, LivingIncomingDamageEvent.class, PacManPellet::onIncomingDamage);
        PetAbilities.on(bus, EventPriority.NORMAL, LivingDeathEvent.class, PacManPellet::onDeath);
        PetAbilities.on(bus, EventPriority.LOW, LivingChangeTargetEvent.class, PacManPellet::onChangeTarget);
        bus.addListener(ServerTickEvent.Post.class, event -> tick(event.getServer(), false));
        bus.addListener(ServerStoppingEvent.class, event -> tick(event.getServer(), true));
    }

    static void clear() {
        FRIGHTENED.clear();
        CHAINS.clear();
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!Pet.PAC_MAN.is(stack) || Pet.PAC_MAN.disabled()) return;
        PetAbilities.cancel(event);
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!Pet.PAC_MAN.awake(stack) && !player.isCreative()) return;
        if (PetRules.recharging(player, COOLDOWN)) return;
        ServerLevel level = player.serverLevel();
        long until = level.getGameTime() + PELLET_TICKS;
        PlayerTeam team = team(level.getScoreboard());
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RANGE),
                mob -> mob instanceof Enemy && mob.isAlive() && !PetRules.isBoss(mob))) {
            FRIGHTENED.put(mob.getUUID(), new Fright(player.getUUID(), level.dimension(), until));
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, PELLET_TICKS, 0, false, false));
            if (level.getScoreboard().getPlayersTeam(mob.getScoreboardName()) == null) {
                level.getScoreboard().addPlayerToTeam(mob.getScoreboardName(), team);
            }
            if (mob.getTarget() == player) mob.setTarget(null);
        }
        CHAINS.put(player.getUUID(), 0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundEvents.pm_wokka.get(), SoundSource.PLAYERS, 0.6F, 1.0F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundEvents.pm_blue.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        PetRules.start(player, COOLDOWN, COOLDOWN_TICKS);
        PetRules.feedCost(player, stack);
    }

    private static PlayerTeam team(Scoreboard scoreboard) {
        PlayerTeam team = scoreboard.getPlayerTeam(TEAM);
        if (team == null) {
            team = scoreboard.addPlayerTeam(TEAM);
            team.setColor(ChatFormatting.BLUE);
        }
        return team;
    }

    private static boolean frightenedBy(Entity entity, Entity owner) {
        Fright fright = FRIGHTENED.get(entity.getUUID());
        return fright != null && owner != null && fright.owner().equals(owner.getUUID()) && entity.level().getGameTime() < fright.until();
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (frightenedBy(event.getEntity(), event.getSource().getEntity())) {
            event.setAmount(event.getAmount() * DAMAGE_MULTIPLIER);
        }
    }

    private static void onChangeTarget(LivingChangeTargetEvent event) {
        Fright fright = FRIGHTENED.get(event.getEntity().getUUID());
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (fright != null && next != null && fright.owner().equals(next.getUUID())
                && event.getEntity().level().getGameTime() < fright.until()) {
            event.setCanceled(true);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (!frightenedBy(dead, player)) return;
        release(level, dead);
        FRIGHTENED.remove(dead.getUUID());
        int chain = CHAINS.merge(player.getUUID(), 1, Integer::sum);
        int step = Math.min(chain, 4);
        int points = 200 << (step - 1);
        ExperienceOrb.award(level, dead.position(), 5 << (step - 1));
        player.getFoodData().eat(4, 0.4F);
        level.playSound(null, dead.getX(), dead.getY(), dead.getZ(), ModSoundEvents.pm_eatghost.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(Component.literal(String.valueOf(points)).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
    }

    private static void release(ServerLevel level, Entity entity) {
        Scoreboard scoreboard = level.getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam(TEAM);
        if (team != null && scoreboard.getPlayersTeam(entity.getScoreboardName()) == team) {
            scoreboard.removePlayerFromTeam(entity.getScoreboardName(), team);
        }
    }

    private static void tick(MinecraftServer server, boolean all) {
        if (FRIGHTENED.isEmpty()) return;
        Iterator<Map.Entry<UUID, Fright>> iterator = FRIGHTENED.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Fright> entry = iterator.next();
            Fright fright = entry.getValue();
            ServerLevel level = server.getLevel(fright.level());
            Entity entity = level == null ? null : level.getEntity(entry.getKey());
            if (entity == null) {
                if (all || level == null || level.getGameTime() >= fright.until()) iterator.remove();
                continue;
            }
            if (all || !entity.isAlive() || level.getGameTime() >= fright.until()) {
                release(level, entity);
                iterator.remove();
                continue;
            }
            if (entity instanceof PathfinderMob mob && (level.getGameTime() + mob.getId()) % 10 == 0) {
                Player owner = level.getPlayerByUUID(fright.owner());
                if (owner != null) {
                    if (mob.getTarget() == owner) mob.setTarget(null);
                    Vec3 away = DefaultRandomPos.getPosAway(mob, 16, 7, owner.position());
                    if (away != null) mob.getNavigation().moveTo(away.x, away.y, away.z, 1.4);
                }
            }
        }
        if (FRIGHTENED.isEmpty()) CHAINS.clear();
    }
}
