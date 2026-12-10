package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.compat.AntarchyInfinityCompat;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class RainbowAntPetItem extends SkillPetItem {
    private static final String RETURN = IntegratedInventoryPets.MODID + ".rainbow_return";
    private static final String WORLD = "world";
    private static final String VISITED = "visited";
    private static final String TRIP = "rainbow_ant_trip";
    private static final int TRIP_COOLDOWN = 100;
    private static final long STALE_RETURN = 2400L;

    public RainbowAntPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/rainbow_ant", foodSource, 2);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasAntarchyInfinity();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.antarchy";
    }

    public static boolean inInfinity(Level level) {
        return OptionalMods.INFINITY.equals(level.dimension().location().getNamespace());
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    private static ResourceLocation world(ItemStack stack) {
        String id = data(stack).getString(WORLD);
        return id.isEmpty() ? null : ResourceLocation.tryParse(id);
    }

    private static boolean exists(MinecraftServer server, ResourceLocation id) {
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
        return server.getLevel(key) != null || server.levelKeys().contains(key);
    }

    @Override
    protected void onActiveTick(ItemStack stack, ServerLevel level, Player player) {
        if (level.getGameTime() % 20L != 0L) {
            return;
        }
        ResourceLocation world = world(stack);
        if (world != null) {
            boolean visited = data(stack).getBoolean(VISITED);
            if (!visited && level.dimension().location().equals(world)) {
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(VISITED, true));
            }
        }
        if (inInfinity(level)) {
            refresh(player, MobEffects.DAMAGE_RESISTANCE, 1, 60);
            refresh(player, MobEffects.FIRE_RESISTANCE, 0, 60);
            refresh(player, MobEffects.WATER_BREATHING, 0, 60);
            refresh(player, MobEffects.NIGHT_VISION, 0, 300);
        }
    }

    private static void refresh(Player player, Holder<MobEffect> effect, int amplifier, int duration) {
        MobEffectInstance current = player.getEffect(effect);
        if (current == null || current.getAmplifier() <= amplifier && current.getDuration() < duration - 40) {
            player.addEffect(new MobEffectInstance(effect, duration, amplifier, true, false, true));
        }
    }

    private static ResourceLocation roll(ServerPlayer player, ItemStack stack) {
        if (!AntarchyInfinityCompat.ready()) {
            return null;
        }
        ResourceLocation id = AntarchyInfinityCompat.randomDimension(player.getRandom());
        if (id != null) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.putString(WORLD, id.toString());
                tag.remove(VISITED);
            });
        }
        return id;
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, TRIP) || AntarchyInfinityCompat.busy(player)) {
            return false;
        }
        if (inInfinity(level) && player.getPersistentData().contains(RETURN)) {
            goBack(player);
            cooldown(player, TRIP, TRIP_COOLDOWN);
            return true;
        }
        ResourceLocation world = world(stack);
        if (sneaking || world == null || data(stack).getBoolean(VISITED) && !exists(level.getServer(), world)) {
            world = roll(player, stack);
            if (world == null) {
                player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.rainbow_ant.no_worlds"), true);
                return false;
            }
        }
        if (level.dimension().location().equals(world)) {
            return false;
        }
        CompoundTag back = new CompoundTag();
        back.putString("dimension", level.dimension().location().toString());
        back.putDouble("x", player.getX());
        back.putDouble("y", player.getY());
        back.putDouble("z", player.getZ());
        back.putFloat("yaw", player.getYRot());
        back.putFloat("pitch", player.getXRot());
        back.putLong("time", level.getGameTime());
        player.getPersistentData().put(RETURN, back);
        effects(level, player.position());
        ResourceLocation target = world;
        if (!AntarchyInfinityCompat.warp(player, target, () -> {
            player.getPersistentData().remove(RETURN);
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.rainbow_ant.failed"), true);
        })) {
            return false;
        }
        cooldown(player, TRIP, TRIP_COOLDOWN);
        return true;
    }

    private static void goBack(ServerPlayer player) {
        CompoundTag back = player.getPersistentData().getCompound(RETURN);
        player.getPersistentData().remove(RETURN);
        ResourceLocation id = ResourceLocation.tryParse(back.getString("dimension"));
        ServerLevel target = id == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        effects(player.serverLevel(), player.position());
        if (target == null) {
            ServerLevel overworld = player.server.overworld();
            Vec3 spawn = Vec3.atBottomCenterOf(overworld.getSharedSpawnPos());
            player.teleportTo(overworld, spawn.x, spawn.y, spawn.z, player.getYRot(), player.getXRot());
        } else {
            player.teleportTo(target, back.getDouble("x"), back.getDouble("y"), back.getDouble("z"), back.getFloat("yaw"), back.getFloat("pitch"));
        }
        player.resetFallDistance();
        effects(player.serverLevel(), player.position());
    }

    public static void tickPlayer(ServerPlayer player) {
        if (player.tickCount % 100 != 0 || !player.getPersistentData().contains(RETURN) || inInfinity(player.level())) {
            return;
        }
        long time = player.getPersistentData().getCompound(RETURN).getLong("time");
        if (player.level().getGameTime() - time > STALE_RETURN && !AntarchyInfinityCompat.busy(player)) {
            player.getPersistentData().remove(RETURN);
        }
    }

    private static void effects(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.0, at.z, 30, 0.3, 0.8, 0.3, 0.05);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    @Override
    protected void extraTooltip(ItemStack stack, List<Component> tooltip) {
        ResourceLocation world = world(stack);
        tooltip.add((world == null ? Component.translatable("tooltip.integrated_inventory_pets.pet_rainbow_ant.no_world")
            : Component.translatable("tooltip.integrated_inventory_pets.pet_rainbow_ant.world", world.getPath())).withStyle(ChatFormatting.GRAY));
    }
}
