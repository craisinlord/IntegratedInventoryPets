package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class DarknessPetItem extends SkillPetItem {
    public static final String BLINDED = "darkness_blinded";
    private static final String LIGHTS_OUT = "darkness_lights_out";
    private static final int COOLDOWN = 1800;
    private static final int DURATION = 300;
    private static final double RANGE = 24.0;
    private static final double HIDE_DISTANCE = 8.0;
    private static final int DARK_LIGHT = 3;
    public static final float BLIND_DAMAGE_BONUS = 2.0F;

    public DarknessPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/darkness", foodSource, 2);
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
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, LIGHTS_OUT)) {
            return false;
        }
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
            candidate -> PetTargets.hittable(candidate, player) && !(candidate instanceof Player) && candidate.distanceTo(player) <= RANGE)) {
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DURATION, 0, false, true, true), player);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DURATION, 0, false, true, true), player);
            if (target instanceof Mob mob && mob.getTarget() == player) {
                mob.setTarget(null);
            }
            PetMarks.mark(target, BLINDED, player.getUUID(), DURATION);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, target.getX(), target.getY(0.8), target.getZ(), 6, 0.3, 0.3, 0.3, 0.01);
        }
        Holder<MobEffect> incarnate = CavesAssets.effect("darkness_incarnate");
        if (incarnate != null) {
            player.addEffect(new MobEffectInstance(incarnate, DURATION, 0, false, true, true));
        }
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, DURATION, 0, false, false, true));
        level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY(0.5), player.getZ(), 60, 2.0, 1.0, 2.0, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), CavesAssets.sound("darkness_incarnate_enter", SoundEvents.WARDEN_EMERGE),
            SoundSource.PLAYERS, 1.0F, 1.0F);
        cooldown(player, LIGHTS_OUT, COOLDOWN);
        return true;
    }

    public static boolean hidden(LivingEntity seeker, Player player) {
        if (PetMarks.markedBy(seeker, BLINDED, player)) {
            return true;
        }
        return seeker.distanceTo(player) > HIDE_DISTANCE && player.level().getMaxLocalRawBrightness(player.blockPosition()) <= DARK_LIGHT;
    }
}
