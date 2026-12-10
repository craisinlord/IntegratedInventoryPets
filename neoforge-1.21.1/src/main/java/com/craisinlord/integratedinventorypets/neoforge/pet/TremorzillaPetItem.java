package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public class TremorzillaPetItem extends SkillPetItem {
    private static final String BREATH = "tremorzilla_breath";
    private static final int COOLDOWN = 2400;
    private static final int CHARGE_TICKS = 30;
    private static final int BEAM_TICKS = 60;
    private static final int PULSE_TICKS = 5;
    private static final double RANGE = 32.0;
    private static final double WIDTH = 1.2;
    private static final float PULSE_FLAT = 15.0F;
    private static final float PULSE_SHARE = 0.08F;
    private static final float BOSS_PULSE_SHARE = 0.025F;
    private static final Map<UUID, Integer> BREATHING = new HashMap<>();
    public static final float HIDE = 0.7F;
    private static final float RECHARGE_PER_HEALTH = 20.0F;

    public TremorzillaPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/tremorzilla", foodSource, 2);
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
        if (BREATHING.containsKey(player.getUUID()) || !ready(player, BREATH)) {
            return false;
        }
        BREATHING.put(player.getUUID(), 0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), CavesAssets.sound("tremorzilla_charge_normal", SoundEvents.BEACON_ACTIVATE),
            SoundSource.PLAYERS, 1.5F, 1.0F);
        cooldown(player, BREATH, COOLDOWN);
        return true;
    }

    public static boolean shrugsOff(DamageSource source) {
        return source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FIRE);
    }

    public static void recharge(Player player, float damage) {
        long left = PetRules.remaining(player, BREATH);
        if (left <= 0L) {
            return;
        }
        long after = left - (long) (damage * RECHARGE_PER_HEALTH);
        if (after <= 0L) {
            PetRules.clearTimer(player, BREATH);
        } else {
            PetRules.start(player, BREATH, after);
        }
    }

    public static void tickAll(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Integer>> iterator = BREATHING.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            int age = entry.getValue() + 1;
            if (player == null || !player.isAlive() || age > CHARGE_TICKS + BEAM_TICKS) {
                if (player != null) {
                    player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                        CavesAssets.sound("tremorzilla_beam_end", SoundEvents.BEACON_DEACTIVATE), SoundSource.PLAYERS, 1.5F, 1.0F);
                }
                iterator.remove();
                continue;
            }
            entry.setValue(age);
            tick(player, age);
        }
    }

    public static void clear() {
        BREATHING.clear();
    }

    private static void tick(ServerPlayer player, int age) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        if (age <= CHARGE_TICKS) {
            ParticleOptions proton = CavesAssets.particle("proton", ParticleTypes.ELECTRIC_SPARK);
            double x = eye.x + (player.getRandom().nextDouble() - 0.5) * 2.0;
            double y = eye.y + (player.getRandom().nextDouble() - 0.5) * 2.0;
            double z = eye.z + (player.getRandom().nextDouble() - 0.5) * 2.0;
            level.sendParticles(proton, x, y, z, 0, eye.x, eye.y, eye.z, 1.0);
            if (age == CHARGE_TICKS) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new TremorzillaBeamPayload(player.getId(), BEAM_TICKS));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), CavesAssets.sound("tremorzilla_beam_start", SoundEvents.WARDEN_SONIC_BOOM),
                    SoundSource.PLAYERS, 2.0F, 1.0F);
            }
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        Vec3 start = eye.add(look.scale(0.5)).subtract(0.0, 0.15, 0.0);
        if ((age - CHARGE_TICKS) % 20 == 1) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), CavesAssets.sound("tremorzilla_beam_loop", SoundEvents.BEACON_AMBIENT),
                SoundSource.PLAYERS, 1.5F, 1.0F);
        }
        if ((age - CHARGE_TICKS) % PULSE_TICKS != 0) {
            return;
        }
        if (block.getType() == HitResult.Type.BLOCK) {
            BlockPos firePos = block.getBlockPos().relative(block.getDirection());
            if (level.isEmptyBlock(firePos) && BaseFireBlock.canBePlacedAt(level, firePos, block.getDirection().getOpposite())
                && level.mayInteract(player, firePos)) {
                level.setBlockAndUpdate(firePos, BaseFireBlock.getState(level, firePos));
            }
        }
        Holder<MobEffect> irradiated = CavesAssets.effect("irradiated");
        AABB area = new AABB(start, end).inflate(WIDTH);
        Vec3 axis = end.subtract(start);
        double axisLength = axis.lengthSqr();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
            candidate -> PetTargets.hittable(candidate, player) && !(candidate instanceof Player))) {
            Vec3 center = target.getBoundingBox().getCenter();
            double t = axisLength < 1.0E-6 ? 0.0 : Math.max(0.0, Math.min(1.0, center.subtract(start).dot(axis) / axisLength));
            Vec3 closest = start.add(axis.scale(t));
            if (closest.distanceTo(center) > WIDTH + target.getBbWidth() * 0.5) {
                continue;
            }
            float share = PetRules.isBoss(target) ? BOSS_PULSE_SHARE : PULSE_SHARE;
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().indirectMagic(player, player), PULSE_FLAT + target.getMaxHealth() * share);
            target.igniteForSeconds(4.0F);
            if (irradiated != null) {
                target.addEffect(new MobEffectInstance(irradiated, 200, 1), player);
            }
        }
    }
}
