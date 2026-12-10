package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.compat.OptionalMods;
import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.compat.LuxtructosaurusCompat;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class LuxtructosaurusPetItem extends SkillPetItem {
    public static final String TEPHRA_TAG = "integrated_inventory_pets.tephra";
    public static final float SCORCH_BONUS = 1.3F;
    private static final String BARRAGE = "luxtructosaurus_barrage";
    private static final String FISSURE = "luxtructosaurus_fissure";
    private static final int BARRAGE_COOLDOWN = 900;
    private static final int FISSURE_COOLDOWN = 600;
    private static final int ROCKS = 12;
    private static final double BARRAGE_RANGE = 32.0;
    private static final double SPREAD = 5.0;
    private static final int FISSURE_LENGTH = 16;
    private static final int FISSURE_START = 2;
    private static final int FISSURE_SPEED = 2;
    private static final int RESTORE_TICKS = 18;
    private static final float TEPHRA_FLAT = 6.0F;
    private static final float TEPHRA_SHARE = 0.06F;
    private static final float FISSURE_FLAT = 8.0F;
    private static final float FISSURE_SHARE = 0.04F;
    private static final float BOSS_SHARE = 0.015F;
    private static final List<Crack> CRACKS = new ArrayList<>();
    private static final List<Patch> PATCHES = new ArrayList<>();

    private static final class Crack {
        private final ServerLevel level;
        private final UUID owner;
        private final Vec3 origin;
        private final Vec3 direction;
        private int step = FISSURE_START;

        private Crack(ServerLevel level, UUID owner, Vec3 origin, Vec3 direction) {
            this.level = level;
            this.owner = owner;
            this.origin = origin;
            this.direction = direction;
        }
    }

    private record Patch(ServerLevel level, BlockPos pos, BlockState original, long restoreAt) {
    }

    public LuxtructosaurusPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/luxtructosaurus", foodSource, 2);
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
        return sneaking ? fissure(level, player) : barrage(level, player);
    }

    private boolean barrage(ServerLevel level, ServerPlayer player) {
        if (!ready(player, BARRAGE)) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(BARRAGE_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 spot;
        if (hit.getType() != HitResult.Type.MISS) {
            spot = hit.getLocation();
        } else {
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(end));
            spot = Vec3.atBottomCenterOf(ground);
        }
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(spot, spot).inflate(SPREAD + 2.0, 6.0, SPREAD + 2.0),
            candidate -> !(candidate instanceof Player) && PetTargets.hittable(candidate, player));
        for (int i = 0; i < ROCKS; i++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
            double radius = Math.sqrt(player.getRandom().nextDouble()) * SPREAD;
            Vec3 from = spot.add(Math.cos(angle) * radius, 16.0 + player.getRandom().nextDouble() * 10.0, Math.sin(angle) * radius);
            Vec3 velocity = new Vec3((player.getRandom().nextDouble() - 0.5) * 0.2, -1.0, (player.getRandom().nextDouble() - 0.5) * 0.2)
                .normalize().scale(1.2 + player.getRandom().nextDouble() * 0.6);
            UUID arc = targets.isEmpty() || player.getRandom().nextFloat() < 0.4F ? null : targets.get(player.getRandom().nextInt(targets.size())).getUUID();
            LuxtructosaurusCompat.tephra(level, player, from, velocity, 1.0F + player.getRandom().nextFloat() * 1.5F, arc, TEPHRA_TAG);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), CavesAssets.sound("luxtructosaurus_roar", SoundEvents.RAVAGER_ROAR),
            SoundSource.PLAYERS, 1.0F, 1.2F);
        cooldown(player, BARRAGE, BARRAGE_COOLDOWN);
        return true;
    }

    private boolean fissure(ServerLevel level, ServerPlayer player) {
        if (!ready(player, FISSURE)) {
            return false;
        }
        Vec3 direction = player.getLookAngle().multiply(1.0, 0.0, 1.0);
        if (direction.lengthSqr() < 1.0E-4) {
            direction = Vec3.directionFromRotation(0.0F, player.getYRot());
        }
        CRACKS.add(new Crack(level, player.getUUID(), player.position(), direction.normalize()));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), CavesAssets.sound("luxtructosaurus_stomp", SoundEvents.GENERIC_EXPLODE.value()),
            SoundSource.PLAYERS, 1.5F, 1.0F);
        cooldown(player, FISSURE, FISSURE_COOLDOWN);
        return true;
    }

    public static boolean isPetTephra(Entity entity) {
        return entity != null && entity.getTags().contains(TEPHRA_TAG) && LuxtructosaurusCompat.isTephra(entity);
    }

    public static float tephraDamage(LivingEntity victim, float amount) {
        float share = PetRules.isBoss(victim) ? BOSS_SHARE : TEPHRA_SHARE;
        victim.igniteForSeconds(5.0F);
        return Math.max(amount, TEPHRA_FLAT + victim.getMaxHealth() * share);
    }

    public static void tickAll(MinecraftServer server) {
        if (!CRACKS.isEmpty()) {
            Iterator<Crack> cracks = CRACKS.iterator();
            while (cracks.hasNext()) {
                Crack crack = cracks.next();
                ServerPlayer owner = server.getPlayerList().getPlayer(crack.owner);
                for (int i = 0; i < FISSURE_SPEED && crack.step <= FISSURE_LENGTH + FISSURE_START; i++) {
                    open(crack, owner);
                    crack.step++;
                }
                if (owner == null || crack.step > FISSURE_LENGTH + FISSURE_START) {
                    cracks.remove();
                }
            }
        }
        if (!PATCHES.isEmpty()) {
            Iterator<Patch> patches = PATCHES.iterator();
            while (patches.hasNext()) {
                Patch patch = patches.next();
                if (patch.level.getGameTime() >= patch.restoreAt && patch.level.isLoaded(patch.pos)) {
                    restore(patch);
                    patches.remove();
                }
            }
        }
    }

    private static void open(Crack crack, ServerPlayer owner) {
        ServerLevel level = crack.level;
        Vec3 at = crack.origin.add(crack.direction.scale(crack.step));
        BlockPos surface = surface(level, BlockPos.containing(at.x, crack.origin.y, at.z));
        if (surface == null) {
            return;
        }
        BlockState state = level.getBlockState(surface);
        if (owner != null && level.mayInteract(owner, surface) && level.getBlockEntity(surface) == null && state.getDestroySpeed(level, surface) >= 0.0F
            && state.isCollisionShapeFullBlock(level, surface)) {
            PATCHES.add(new Patch(level, surface.immutable(), state, level.getGameTime() + RESTORE_TICKS));
            level.setBlock(surface, LuxtructosaurusCompat.fissure(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        Vec3 top = Vec3.atBottomCenterOf(surface.above());
        level.sendParticles(ParticleTypes.LAVA, top.x, top.y, top.z, 4, 0.3, 0.1, 0.3, 0.0);
        level.sendParticles(CavesAssets.particle("red_vent_smoke", ParticleTypes.LARGE_SMOKE), top.x, top.y, top.z, 3, 0.3, 0.2, 0.3, 0.05);
        if (owner == null) {
            return;
        }
        DamageSource source = level.damageSources().indirectMagic(owner, owner);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(top, top).inflate(1.5, 2.5, 1.5),
            candidate -> !(candidate instanceof Player) && PetTargets.hittable(candidate, owner))) {
            float share = PetRules.isBoss(target) ? BOSS_SHARE : FISSURE_SHARE;
            target.invulnerableTime = 0;
            target.igniteForSeconds(6.0F);
            target.hurt(source, FISSURE_FLAT + target.getMaxHealth() * share);
            if (!PetRules.isBoss(target)) {
                target.setDeltaMovement(target.getDeltaMovement().x, 0.9, target.getDeltaMovement().z);
                target.hurtMarked = true;
            }
        }
    }

    private static BlockPos surface(ServerLevel level, BlockPos start) {
        BlockPos.MutableBlockPos pos = start.mutable().move(0, 2, 0);
        for (int i = 0; i < 6; i++) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.isCollisionShapeFullBlock(level, pos) && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
                return pos.immutable();
            }
            pos.move(0, -1, 0);
        }
        return null;
    }

    private static void restore(Patch patch) {
        if (patch.level.getBlockEntity(patch.pos) == null) {
            patch.level.setBlock(patch.pos, patch.original, Block.UPDATE_ALL);
        }
    }

    public static void clear() {
        CRACKS.clear();
        for (Patch patch : PATCHES) {
            restore(patch);
        }
        PATCHES.clear();
    }

}
