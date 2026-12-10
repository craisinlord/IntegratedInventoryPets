package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.joml.Vector3f;

public class RaycatPetItem extends SkillPetItem {
    private static final String CHARGE = "charge";
    private static final String BURST = "raycat_gamma_burst";
    private static final int COOLDOWN = 200;
    private static final double RANGE = 12.0;
    private static final float ABSORB = 0.2F;
    private static final float MAX_CHARGE = 100.0F;
    private static final float MULTIPLIER = 3.0F;
    private static final ParticleOptions GLOW = new DustParticleOptions(new Vector3f(0.45F, 1.0F, 0.3F), 1.5F);

    public RaycatPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/raycat", foodSource, 2);
    }

    @Override
    public boolean isAvailable() {
        return OptionalMods.hasAlexsCaves();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.alexscaves";
    }

    private static float charge(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getFloat(CHARGE);
    }

    private static void setCharge(ItemStack stack, float charge) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (charge <= 0.0F) {
                tag.remove(CHARGE);
            } else {
                tag.putFloat(CHARGE, charge);
            }
        });
    }

    public float absorb(Player player, float amount) {
        ItemStack stack = activePet(player);
        if (stack.isEmpty() || amount <= 0.0F) {
            return amount;
        }
        float soaked = amount * ABSORB;
        float stored = charge(stack);
        if (stored < MAX_CHARGE) {
            setCharge(stack, Math.min(MAX_CHARGE, stored + soaked));
        }
        return amount - soaked;
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, BURST)) {
            return false;
        }
        float stored = charge(stack);
        if (stored < 1.0F) {
            player.displayClientMessage(Component.translatable("message.integrated_inventory_pets.raycat.no_charge"), true);
            return false;
        }
        float damage = stored * MULTIPLIER;
        int amplifier = Mth.clamp((int) (stored / 25.0F), 0, 3);
        Holder<MobEffect> irradiated = CavesAssets.effect("irradiated");
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
            candidate -> PetTargets.hostile(candidate, player) && candidate.distanceTo(player) <= RANGE)) {
            target.hurt(level.damageSources().indirectMagic(player, player), damage);
            if (irradiated != null) {
                target.addEffect(new MobEffectInstance(irradiated, 200, amplifier), player);
            }
            level.sendParticles(CavesAssets.particle("raygun_explosion", GLOW), target.getX(), target.getY(0.5), target.getZ(), 2, 0.2, 0.3, 0.2, 0.0);
        }
        ParticleOptions burst = CavesAssets.particle("tremorzilla_explosion", GLOW);
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI * 2.0 / 16.0;
            level.sendParticles(burst, player.getX() + Math.cos(angle) * 2.5, player.getY(0.5), player.getZ() + Math.sin(angle) * 2.5, 1, 0.0, 0.0, 0.0, 0.0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), CavesAssets.sound("raycat_absorb", SoundEvents.BEACON_POWER_SELECT),
            SoundSource.PLAYERS, 1.2F, 0.8F);
        setCharge(stack, 0.0F);
        cooldown(player, BURST, COOLDOWN);
        return true;
    }

    @Override
    protected void extraTooltip(ItemStack stack, List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.integrated_inventory_pets.pet_raycat.charge", (int) charge(stack), (int) MAX_CHARGE)
            .withStyle(ChatFormatting.GRAY));
    }
}
