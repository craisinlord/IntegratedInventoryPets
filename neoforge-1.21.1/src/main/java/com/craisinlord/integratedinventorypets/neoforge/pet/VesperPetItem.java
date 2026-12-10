package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class VesperPetItem extends SkillPetItem {
    public static final String MARKED = "vesper_marked";
    private static final String SONAR = "vesper_sonar";
    private static final int COOLDOWN = 600;
    private static final int DURATION = 300;
    private static final double RANGE = 48.0;
    public static final float MARK_DAMAGE_BONUS = 1.25F;

    public VesperPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/vesper", foodSource, 2);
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
        if (level.getGameTime() % 10L != 0L) {
            return;
        }
        if (player.hasEffect(MobEffects.BLINDNESS)) {
            player.removeEffect(MobEffects.BLINDNESS);
        }
        if (player.hasEffect(MobEffects.DARKNESS)) {
            player.removeEffect(MobEffects.DARKNESS);
        }
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, SONAR)) {
            return false;
        }
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RANGE),
            mob -> mob.isAlive() && mob.distanceTo(player) <= RANGE);
        int[] ids = new int[mobs.size()];
        for (int i = 0; i < mobs.size(); i++) {
            Mob mob = mobs.get(i);
            ids[i] = mob.getId();
            PetMarks.mark(mob, MARKED, player.getUUID(), DURATION);
        }
        PacketDistributor.sendToPlayer(player, new SonarPayload(ids, DURATION));
        net.minecraft.core.particles.ParticleOptions sonar = CavesAssets.particle("forsaken_sonar", ParticleTypes.SONIC_BOOM);
        for (int i = 0; i < 12; i++) {
            float yaw = i * 30.0F;
            double rad = Math.toRadians(yaw);
            for (int ring = 1; ring <= 3; ring++) {
                double distance = ring * 1.5;
                level.sendParticles(sonar, player.getX() - Math.sin(rad) * distance, player.getY(0.6), player.getZ() + Math.cos(rad) * distance,
                    0, -1.0, 0.0, yaw, 1.0);
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), CavesAssets.sound("vesper_scream", SoundEvents.BAT_AMBIENT),
            SoundSource.PLAYERS, 1.0F, 1.0F);
        cooldown(player, SONAR, COOLDOWN);
        return true;
    }
}
