package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.compat.DimDoorsCompat;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class DimensionalDoorPetItem extends SkillPetItem {
    private static final String RETURN = IntegratedInventoryPets.MODID + ".door_return";
    private static final String RETURN_PENDING = IntegratedInventoryPets.MODID + ".door_return_pending";
    private static final String POCKET = "pocket";
    private static final String TRIP = "door_trip";
    private static final int TRIP_COOLDOWN = 100;

    public DimensionalDoorPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/dimensional_door", foodSource, 2);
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
    protected void onActiveTick(ItemStack stack, ServerLevel level, Player player) {
        if (level.getGameTime() % 20L != 0L || !(DimDoorsCompat.inPocket(level) || DimDoorsCompat.inLimbo(level))) {
            return;
        }
        refresh(player, MobEffects.MOVEMENT_SPEED, 1);
        refresh(player, MobEffects.REGENERATION, 0);
    }

    private static void refresh(Player player, Holder<MobEffect> effect, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        if (current == null || current.getAmplifier() <= amplifier && current.getDuration() < 40) {
            player.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false, true));
        }
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, TRIP)) {
            return false;
        }
        boolean moved = insidePetPocket(player) ? goBack(player) : goIn(level, player, stack);
        if (moved) {
            cooldown(player, TRIP, TRIP_COOLDOWN);
        }
        return moved;
    }

    public static boolean insidePetPocket(Player player) {
        return DimDoorsCompat.inPersonalPocket(player.level()) && player.getPersistentData().contains(RETURN);
    }

    private static UUID pocketId(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.hasUUID(POCKET)) {
            return tag.getUUID(POCKET);
        }
        UUID id = UUID.randomUUID();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> data.putUUID(POCKET, id));
        return id;
    }

    private static boolean goIn(ServerLevel level, ServerPlayer player, ItemStack stack) {
        CompoundTag back = new CompoundTag();
        back.putString("dimension", level.dimension().location().toString());
        back.putDouble("x", player.getX());
        back.putDouble("y", player.getY());
        back.putDouble("z", player.getZ());
        back.putFloat("yaw", player.getYRot());
        back.putFloat("pitch", player.getXRot());
        Vec3 at = player.position();
        effects(level, at);
        if (!DimDoorsCompat.enterPocket(player, pocketId(stack))) {
            return false;
        }
        player.getPersistentData().put(RETURN, back);
        effects(player.serverLevel(), player.position());
        return true;
    }

    public static boolean goBack(ServerPlayer player) {
        CompoundTag back = player.getPersistentData().getCompound(RETURN);
        player.getPersistentData().remove(RETURN);
        player.getPersistentData().remove(RETURN_PENDING);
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
        return true;
    }

    public static boolean redirectExit(ServerPlayer player, ResourceKey<Level> destination) {
        if (!insidePetPocket(player) || player.isDeadOrDying() || !destination.location().getPath().equals("limbo")
            || !destination.location().getNamespace().equals(OptionalMods.DIMENSIONAL_DOORS)) {
            return false;
        }
        player.getPersistentData().putBoolean(RETURN_PENDING, true);
        return true;
    }

    public static void tickPlayer(ServerPlayer player) {
        if (player.getPersistentData().getBoolean(RETURN_PENDING)) {
            goBack(player);
            return;
        }
        if (player.tickCount % 20 == 0 && player.getPersistentData().contains(RETURN) && !DimDoorsCompat.inPersonalPocket(player.level())) {
            player.getPersistentData().remove(RETURN);
        }
    }

    private static void effects(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.0, at.z, 30, 0.3, 0.8, 0.3, 0.05);
        level.playSound(null, at.x, at.y, at.z, sound(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static SoundEvent sound() {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath(OptionalMods.DIMENSIONAL_DOORS, "rift_door"));
        return event != null ? event : SoundEvents.WOODEN_DOOR_OPEN;
    }
}
