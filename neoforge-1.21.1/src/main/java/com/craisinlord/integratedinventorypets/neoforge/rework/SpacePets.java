package com.craisinlord.integratedinventorypets.neoforge.rework;

import com.craisinlord.anthology.effect.AnthologyEffects;
import com.craisinlord.anthology.time.TimeDilationApi;
import com.craisinlord.anthology.time.TimeDilationFieldEntity;
import com.craisinlord.anthology.time.TimeDilationHooks;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules.Pet;
import com.inventorypets.init.ModDataComponents;
import com.inventorypets.init.ModSoundEvents;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

final class SpacePets {
    private static final String MOON_COOLDOWN = "moon_cooldown";
    private static final String BLACK_HOLE_COOLDOWN = "black_hole_cooldown";
    private static final double MOON_RANGE = 16.0;
    private static final int MOON_TICKS = 100;
    private static final int MOON_COOLDOWN_TICKS = 800;
    private static final double FIELD_RADIUS = 10.0;
    private static final double FIELD_RATE = 0.2;
    private static final int FIELD_TICKS = 200;
    private static final int BLACK_HOLE_COOLDOWN_TICKS = 900;
    private static final Set<UUID> FIELDS = ConcurrentHashMap.newKeySet();

    private SpacePets() {
    }

    static void register(IEventBus bus) {
        PetAbilities.on(bus, EventPriority.NORMAL, PlayerInteractEvent.RightClickItem.class, SpacePets::onRightClickItem);
        TimeDilationHooks.addFieldExclusion((field, entity) -> FIELDS.contains(field.getUUID())
                && (entity instanceof Player || entity instanceof TamableAnimal tamed && tamed.isTame()));
    }

    static void clear() {
        FIELDS.clear();
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        boolean moon = Pet.MOON.is(stack);
        boolean blackHole = Pet.BLACK_HOLE.is(stack);
        if (!moon && !blackHole) return;
        Pet pet = moon ? Pet.MOON : Pet.BLACK_HOLE;
        if (pet.disabled()) return;
        PetAbilities.cancel(event);
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (blackHole && player.isShiftKeyDown()) {
            toggleAttract(player, stack);
            return;
        }
        if (!pet.awake(stack) && !player.isCreative()) return;
        if (moon) {
            moonfall(player, stack);
        } else {
            blackHole(player, stack);
        }
    }

    private static void moonfall(ServerPlayer player, ItemStack stack) {
        if (PetRules.recharging(player, MOON_COOLDOWN)) return;
        ServerLevel level = player.serverLevel();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(MOON_RANGE),
                mob -> mob instanceof Enemy && mob.isAlive() && !PetRules.isBoss(mob))) {
            mob.addEffect(new MobEffectInstance(AnthologyEffects.inverted(), MOON_TICKS, 0), player);
            level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundEvents.moon.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        PetRules.start(player, MOON_COOLDOWN, MOON_COOLDOWN_TICKS);
        PetRules.feedCost(player, stack);
    }

    private static void blackHole(ServerPlayer player, ItemStack stack) {
        if (PetRules.recharging(player, BLACK_HOLE_COOLDOWN)) return;
        ServerLevel level = player.serverLevel();
        TimeDilationFieldEntity field = TimeDilationApi.createField(level, player.position(), FIELD_RADIUS, FIELD_RATE, FIELD_TICKS,
                player.getUUID(), true);
        FIELDS.add(field.getUUID());
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundEvents.black_hole.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundEvents.time_warp.get(), SoundSource.PLAYERS, 0.6F, 0.8F);
        PetRules.start(player, BLACK_HOLE_COOLDOWN, BLACK_HOLE_COOLDOWN_TICKS);
        PetRules.feedCost(player, stack);
    }

    private static void toggleAttract(ServerPlayer player, ItemStack stack) {
        boolean on = !Boolean.TRUE.equals(stack.get(ModDataComponents.ATTRACT_ITEMS));
        stack.set(ModDataComponents.ATTRACT_ITEMS, on);
        player.displayClientMessage(Component.translatable(on ? "item.blackhole.on" : "item.blackhole.off"), true);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                on ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.PLAYERS, 0.7F, on ? 1.3F : 1.1F);
    }
}
