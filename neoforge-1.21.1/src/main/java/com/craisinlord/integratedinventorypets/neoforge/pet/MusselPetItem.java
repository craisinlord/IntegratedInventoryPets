package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;

public class MusselPetItem extends SkillPetItem {
    private static final String PEARLS = "pearls";
    private static final String GROWTH = IntegratedInventoryPets.MODID + ".mussel_growth";
    private static final String HARVEST = "mussel_harvest";
    private static final int GROWTH_NEEDED = 1800;
    private static final int GROWTH_DRY = 3;
    private static final int GROWTH_WET = 10;
    private static final int MAX_PEARLS = 16;

    public MusselPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/mussel", foodSource, 2);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasAlexsCaves();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.alexscaves";
    }

    @Override
    protected void onActiveTick(ItemStack stack, ServerLevel level, Player player) {
        if (level.getGameTime() % 20L != 0L || pearls(stack) >= MAX_PEARLS) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        int growth = data.getInt(GROWTH) + (player.isUnderWater() ? GROWTH_WET : GROWTH_DRY);
        if (growth >= GROWTH_NEEDED) {
            growth = 0;
            int count = pearls(stack) + 1;
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(PEARLS, count));
        }
        data.putInt(GROWTH, growth);
    }

    private static int pearls(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(PEARLS);
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, HARVEST, false)) {
            return false;
        }
        int count = pearls(stack);
        if (count <= 0) {
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.mussel.no_pearls"), true);
            return false;
        }
        ItemStack pearls = new ItemStack(BuiltInRegistries.ITEM.get(CavesAssets.id("pearl")), count);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(PEARLS));
        if (!player.getInventory().add(pearls)) {
            player.drop(pearls, false);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        cooldown(player, HARVEST, 10);
        return true;
    }

    @Override
    protected void extraTooltip(ItemStack stack, List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.integrated_inventory_pets.pet_mussel.pearls", pearls(stack)).withStyle(ChatFormatting.GRAY));
    }

    public static boolean isProjectile(DamageSource source) {
        return source.getDirectEntity() instanceof Projectile || source.is(DamageTypeTags.IS_PROJECTILE);
    }

    public static void bounce(ServerPlayer player, Projectile projectile) {
        Vec3 motion = projectile.getDeltaMovement();
        if (projectile instanceof AbstractHurtingProjectile) {
            player.serverLevel().sendParticles(ParticleTypes.SMOKE, projectile.getX(), projectile.getY(), projectile.getZ(), 8, 0.1, 0.1, 0.1, 0.02);
            projectile.discard();
        } else {
            Vec3 back = new Vec3(-motion.x, 0.0, -motion.z);
            Vec3 push = back.lengthSqr() < 1.0E-4 ? Vec3.ZERO : back.normalize().scale(0.6);
            Vec3 at = projectile.position().add(push);
            projectile.setPos(at.x, at.y, at.z);
            projectile.setDeltaMovement(push.scale(0.15).add(0.0, -0.1, 0.0));
            projectile.hasImpulse = true;
        }
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.6F, 1.3F);
    }
}
