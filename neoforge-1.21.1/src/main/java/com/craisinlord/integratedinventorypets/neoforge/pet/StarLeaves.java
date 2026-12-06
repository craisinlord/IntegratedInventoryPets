package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.neoforge.registry.IntegratedInventoryPetsNeoforgeItems;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class StarLeaves {
    public static final String MARK = IntegratedInventoryPets.MODID + ".star_leaf";
    public static final String MUTED = IntegratedInventoryPets.MODID + ".leafy_muted";

    private static final int STORM_SHOTS = 30;
    private static final double STORM_RANGE = 32.0;
    private static final double LEAF_SPEED = 1.8;
    private static final int LEAF_LIFE = 40;
    private static final float LEAF_DAMAGE = 10.0F;
    private static final int SLOW_TICKS = 60;
    private static final int MAX_SLOW = 3;

    private static final double GUARD_RANGE = 16.0;

    private static final double FAQ_RANGE = 24.0;
    private static final int FAQ_TARGETS = 16;
    private static final int MUTE_TICKS = 160;
    private static final double BOMB_HEIGHT = 14.0;
    private static final double BOMB_SPEED = 2.0;
    private static final int BOMB_LIFE = 50;
    private static final float BOMB_DAMAGE = 60.0F;
    private static final float BURST_DAMAGE = 20.0F;
    private static final double BURST_RADIUS = 4.0;
    private static final float STORM_HEALTH_SHARE = 0.0075F;
    private static final float STORM_BOSS_HEALTH_SHARE = 0.003F;

    private static final List<Leaf> FLYING = new ArrayList<>();
    private static final List<Volley> VOLLEYS = new ArrayList<>();
    private static final Map<UUID, Muted> MUTES = new HashMap<>();

    private StarLeaves() {
    }

    private enum Kind {
        LEAF(0.7F, LEAF_LIFE, 0.35),
        STORM(0.7F, LEAF_LIFE, 0.35),
        BOMB(2.6F, BOMB_LIFE, 0.6);

        private final float scale;
        private final int life;
        private final double turn;

        Kind(float scale, int life, double turn) {
            this.scale = scale;
            this.life = life;
            this.turn = turn;
        }
    }

    private record Muted(ServerLevel level, UUID owner, long until) {
    }

    private static final class Volley {
        private final ServerLevel level;
        private final UUID owner;
        private int left = STORM_SHOTS;

        private Volley(ServerLevel level, UUID owner) {
            this.level = level;
            this.owner = owner;
        }
    }

    private static final class Leaf {
        private final ServerLevel level;
        private final Display.ItemDisplay display;
        private final UUID owner;
        private final Kind kind;
        private final LivingEntity target;
        private Vec3 pos;
        private Vec3 velocity;
        private int age;

        private Leaf(ServerLevel level, Display.ItemDisplay display, UUID owner, Kind kind, LivingEntity target, Vec3 pos, Vec3 velocity) {
            this.level = level;
            this.display = display;
            this.owner = owner;
            this.kind = kind;
            this.target = target;
            this.pos = pos;
            this.velocity = velocity;
        }
    }

    public static void storm(ServerLevel level, Player player) {
        VOLLEYS.add(new Volley(level, player.getUUID()));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 1.2F, 0.6F);
    }

    public static void guard(ServerLevel level, Player player) {
        LivingEntity target = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(GUARD_RANGE),
                candidate -> PetTargets.hostile(candidate, player) && player.hasLineOfSight(candidate))
            .stream().min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(player))).orElse(null);
        if (target == null) {
            return;
        }
        Vec3 start = player.getEyePosition().add(0.0, 0.4, 0.0);
        spawn(level, player, Kind.LEAF, target, start, aimAt(start, target).scale(LEAF_SPEED));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AZALEA_LEAVES_HIT, SoundSource.PLAYERS, 0.5F, 1.6F);
    }

    public static int faq(ServerLevel level, Player player) {
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(FAQ_RANGE),
                candidate -> PetTargets.hostile(candidate, player) && candidate.distanceToSqr(player) <= FAQ_RANGE * FAQ_RANGE)
            .stream().sorted(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(player))).limit(FAQ_TARGETS).toList();
        for (LivingEntity target : targets) {
            if (target instanceof Mob mob && !PetRules.isBoss(mob)) {
                mute(level, mob, player.getUUID());
            }
            Vec3 start = target.position().add(0.0, BOMB_HEIGHT, 0.0);
            spawn(level, player, Kind.BOMB, target, start, new Vec3(0.0, -BOMB_SPEED, 0.0));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.5F, 1.2F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BIG_DRIPLEAF_TILT_DOWN, SoundSource.PLAYERS, 1.5F, 0.6F);
        return targets.size();
    }

    private static void mute(ServerLevel level, Mob mob, UUID owner) {
        if (!mob.isNoAi() || mob.getTags().contains(MUTED)) {
            mob.setNoAi(true);
            mob.addTag(MUTED);
            mob.setTarget(null);
            MUTES.put(mob.getUUID(), new Muted(level, owner, level.getGameTime() + MUTE_TICKS));
        }
    }

    private static void unmute(Entity entity) {
        if (entity instanceof Mob mob && mob.getTags().remove(MUTED)) {
            mob.setNoAi(false);
        }
    }

    public static boolean isLeftover(Entity entity) {
        return entity.getTags().contains(MARK);
    }

    public static void onLoaded(Entity entity) {
        if (entity.getTags().contains(MUTED) && !MUTES.containsKey(entity.getUUID())) {
            unmute(entity);
        }
    }

    public static void clear() {
        FLYING.forEach(leaf -> leaf.display.discard());
        FLYING.clear();
        VOLLEYS.clear();
        MUTES.forEach((id, muted) -> {
            Entity entity = muted.level().getEntity(id);
            if (entity != null) {
                unmute(entity);
            }
        });
        MUTES.clear();
    }

    public static void tickAll() {
        Iterator<Map.Entry<UUID, Muted>> mutes = MUTES.entrySet().iterator();
        while (mutes.hasNext()) {
            Map.Entry<UUID, Muted> entry = mutes.next();
            Muted muted = entry.getValue();
            Entity entity = muted.level().getEntity(entry.getKey());
            if (entity == null || !entity.isAlive() || muted.level().getGameTime() >= muted.until()) {
                if (entity != null) {
                    unmute(entity);
                    if (entity.isAlive() && entity instanceof Mob mob) {
                        FaqConverts.convert(muted.level(), mob, muted.owner());
                    }
                }
                mutes.remove();
            } else if (muted.level().getGameTime() % 5L == 0L) {
                muted.level().sendParticles(ParticleTypes.COMPOSTER, entity.getX(), entity.getY() + entity.getBbHeight() + 0.3, entity.getZ(), 2, 0.2, 0.1, 0.2, 0.0);
            }
        }
        Iterator<Volley> volleys = VOLLEYS.iterator();
        while (volleys.hasNext()) {
            Volley volley = volleys.next();
            Player player = volley.level.getPlayerByUUID(volley.owner);
            if (player == null || !player.isAlive() || player.level() != volley.level) {
                volleys.remove();
                continue;
            }
            stormShot(volley.level, player, STORM_SHOTS - volley.left);
            if (--volley.left <= 0) {
                volleys.remove();
            }
        }
        Iterator<Leaf> leaves = FLYING.iterator();
        while (leaves.hasNext()) {
            Leaf leaf = leaves.next();
            if (leaf.display.isRemoved() || !fly(leaf)) {
                leaf.display.discard();
                leaves.remove();
            }
        }
    }

    private static void stormShot(ServerLevel level, Player player, int index) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(STORM_RANGE),
                candidate -> PetTargets.hostile(candidate, player) && candidate.getEyePosition().subtract(eye).normalize().dot(look) > 0.3
                    && candidate.distanceToSqr(player) <= STORM_RANGE * STORM_RANGE && player.hasLineOfSight(candidate))
            .stream().sorted(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(player))).toList();
        RandomSource random = player.getRandom();
        Vec3 side = look.cross(new Vec3(0.0, 1.0, 0.0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
        Vec3 start = eye.add(look.scale(0.8)).add(side.scale((random.nextDouble() - 0.5) * 1.6)).add(0.0, (random.nextDouble() - 0.3) * 0.8, 0.0);
        LivingEntity target = targets.isEmpty() ? null : targets.get(index % targets.size());
        Vec3 direction = target == null
            ? Vec3.directionFromRotation(player.getXRot() + (float) ((random.nextDouble() - 0.5) * 6.0),
                player.getYRot() + (float) ((random.nextDouble() - 0.5) * 6.0))
            : aimAt(start, target).add(side.scale((random.nextDouble() - 0.5) * 0.8)).normalize();
        spawn(level, player, Kind.STORM, target, start, direction.scale(LEAF_SPEED));
        if (index % 2 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AZALEA_LEAVES_HIT, SoundSource.PLAYERS, 0.7F,
                1.3F + random.nextFloat() * 0.5F);
        }
    }

    private static Vec3 aimAt(Vec3 from, LivingEntity target) {
        Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(from);
        return to.lengthSqr() < 1.0E-6 ? new Vec3(0.0, -1.0, 0.0) : to.normalize();
    }

    private static void spawn(ServerLevel level, Player player, Kind kind, LivingEntity target, Vec3 start, Vec3 velocity) {
        Display.ItemDisplay display = EntityType.ITEM_DISPLAY.create(level);
        if (display == null) {
            return;
        }
        display.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        display.addTag(MARK);
        CompoundTag tag = new CompoundTag();
        display.saveWithoutId(tag);
        tag.put("item", new ItemStack(IntegratedInventoryPetsNeoforgeItems.STAR_LEAF.get()).save(level.registryAccess()));
        tag.putString("item_display", "fixed");
        tag.putString("billboard", "center");
        tag.putInt("teleport_duration", 1);
        tag.put("transformation", transformation(kind.scale));
        display.load(tag);
        level.addFreshEntity(display);
        FLYING.add(new Leaf(level, display, player.getUUID(), kind, target, start, velocity));
    }

    private static CompoundTag transformation(float scale) {
        CompoundTag tag = new CompoundTag();
        tag.put("left_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
        tag.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
        tag.put("translation", floats(0.0F, 0.0F, 0.0F));
        tag.put("scale", floats(scale, scale, scale));
        return tag;
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) {
            list.add(FloatTag.valueOf(value));
        }
        return list;
    }

    private static boolean fly(Leaf leaf) {
        ServerLevel level = leaf.level;
        Player owner = level.getPlayerByUUID(leaf.owner);
        if (owner == null || leaf.age++ > leaf.kind.life) {
            return false;
        }
        if (leaf.target != null && leaf.target.isAlive() && leaf.target.level() == level) {
            double speed = leaf.velocity.length();
            Vec3 steer = leaf.velocity.normalize().scale(1.0 - leaf.kind.turn).add(aimAt(leaf.pos, leaf.target).scale(leaf.kind.turn));
            leaf.velocity = steer.normalize().scale(speed);
        }
        Vec3 from = leaf.pos;
        Vec3 to = from.add(leaf.velocity);
        boolean bomb = leaf.kind == Kind.BOMB;
        BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, leaf.display));
        boolean blocked = block.getType() != HitResult.Type.MISS && !(bomb && leaf.age < 4);
        if (blocked) {
            to = block.getLocation();
        }
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level, leaf.display, from, to,
            new AABB(from, to).inflate(bomb ? 1.5 : 0.8), candidate -> PetTargets.hittable(candidate, owner));
        if (entity != null && entity.getEntity() instanceof LivingEntity target) {
            hit(leaf, owner, target, entity.getLocation());
            return false;
        }
        if (blocked) {
            if (bomb) {
                burst(leaf, owner, to, null);
            } else {
                level.sendParticles(leafParticle(), to.x, to.y, to.z, 3, 0.05, 0.05, 0.05, 0.05);
            }
            return false;
        }
        leaf.pos = to;
        leaf.display.moveTo(to.x, to.y, to.z, 0.0F, 0.0F);
        if (bomb) {
            level.sendParticles(ParticleTypes.COMPOSTER, to.x, to.y, to.z, 3, 0.3, 0.3, 0.3, 0.0);
        }
        return true;
    }

    private static ItemParticleOption leafParticle() {
        return new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(IntegratedInventoryPetsNeoforgeItems.STAR_LEAF.get()));
    }

    private static DamageSource source(Leaf leaf, Player owner) {
        return leaf.level.damageSources().thrown(leaf.display, owner);
    }

    private static void hit(Leaf leaf, Player owner, LivingEntity target, Vec3 where) {
        target.invulnerableTime = 0;
        if (leaf.kind == Kind.BOMB) {
            target.hurt(source(leaf, owner), BOMB_DAMAGE);
            burst(leaf, owner, where, target);
            return;
        }
        float damage = LEAF_DAMAGE;
        if (leaf.kind == Kind.STORM) {
            damage += target.getMaxHealth() * (PetRules.isBoss(target) ? STORM_BOSS_HEALTH_SHARE : STORM_HEALTH_SHARE);
        }
        target.hurt(source(leaf, owner), damage);
        MobEffectInstance slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        int amplifier = slow == null ? 0 : Math.min(slow.getAmplifier() + 1, MAX_SLOW);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, amplifier), owner);
        leaf.level.sendParticles(leafParticle(), where.x, where.y, where.z, 4, 0.1, 0.1, 0.1, 0.08);
    }

    private static void burst(Leaf leaf, Player owner, Vec3 center, LivingEntity struck) {
        ServerLevel level = leaf.level;
        AABB area = new AABB(center, center).inflate(BURST_RADIUS);
        for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, area, candidate -> candidate != struck && PetTargets.hostile(candidate, owner))) {
            if (nearby.distanceToSqr(center) <= BURST_RADIUS * BURST_RADIUS) {
                nearby.invulnerableTime = 0;
                nearby.hurt(source(leaf, owner), BURST_DAMAGE);
            }
        }
        level.sendParticles(leafParticle(), center.x, center.y, center.z, 40, 0.6, 0.6, 0.6, 0.25);
        level.sendParticles(ParticleTypes.COMPOSTER, center.x, center.y, center.z, 30, 1.6, 1.0, 1.6, 0.0);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.PLAYERS, 1.5F, 0.7F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6F, 1.6F);
    }
}
