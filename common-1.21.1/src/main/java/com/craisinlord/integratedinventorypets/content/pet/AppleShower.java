package com.craisinlord.integratedinventorypets.content.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AppleShower {
    public static final String MARK = IntegratedInventoryPets.MODID + ".falling_apple";
    private static final double RADIUS = 7.0;
    private static final int DURATION = 100;
    private static final int PULSE = 20;
    private static final int APPLES_PER_TICK = 2;
    private static final float GOLDEN_CHANCE = 0.2F;
    private static final float MOB_DAMAGE = 3.0F;
    private static final List<AppleShower> ACTIVE = new ArrayList<>();

    private final ServerLevel level;
    private final Vec3 center;
    private final UUID caster;
    private final long end;
    private final Set<UUID> shielded = new HashSet<>();
    private final List<Falling> apples = new ArrayList<>();

    private AppleShower(ServerLevel level, Vec3 center, UUID caster) {
        this.level = level;
        this.center = center;
        this.caster = caster;
        this.end = level.getGameTime() + DURATION;
    }

    private record Falling(Display.ItemDisplay entity, ItemStack stack, double speed) {
    }

    public static void start(ServerLevel level, Player caster) {
        ACTIVE.add(new AppleShower(level, caster.position(), caster.getUUID()));
        level.playSound(null, caster.blockPosition(), SoundEvents.COW_AMBIENT, SoundSource.PLAYERS, 1.2F, 0.9F);
        level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    public static void tickAll() {
        Iterator<AppleShower> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            AppleShower shower = iterator.next();
            if (!shower.tick()) {
                shower.apples.forEach(falling -> falling.entity().discard());
                iterator.remove();
            }
        }
    }

    public static void clear() {
        ACTIVE.forEach(shower -> shower.apples.forEach(falling -> falling.entity().discard()));
        ACTIVE.clear();
    }

    public static boolean isLeftover(Entity entity) {
        return entity.getTags().contains(MARK);
    }

    private boolean tick() {
        long now = level.getGameTime();
        boolean raining = now < end;
        if (raining) {
            for (int i = 0; i < APPLES_PER_TICK; i++) {
                spawnApple();
            }
            if ((end - now) % PULSE == 0) {
                pulse();
            }
        }
        moveApples();
        return raining || !apples.isEmpty();
    }

    private boolean solid(BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private void spawnApple() {
        RandomSource random = level.getRandom();
        double angle = random.nextDouble() * Math.PI * 2.0;
        double distance = Math.sqrt(random.nextDouble()) * RADIUS;
        double x = center.x + Math.cos(angle) * distance;
        double z = center.z + Math.sin(angle) * distance;
        double y = center.y + 1.0;
        for (int step = 0; step < 8 && !solid(BlockPos.containing(x, y + 1.0, z)); step++) {
            y += 1.0;
        }
        Display.ItemDisplay display = EntityType.ITEM_DISPLAY.create(level);
        if (display == null) {
            return;
        }
        ItemStack apple = new ItemStack(random.nextFloat() < GOLDEN_CHANCE ? Items.GOLDEN_APPLE : Items.APPLE);
        display.moveTo(x, y, z, random.nextFloat() * 360.0F, 0.0F);
        display.addTag(MARK);
        CompoundTag tag = new CompoundTag();
        display.saveWithoutId(tag);
        tag.put("item", apple.save(level.registryAccess()));
        tag.putString("item_display", "ground");
        tag.putInt("teleport_duration", 2);
        display.load(tag);
        level.addFreshEntity(display);
        apples.add(new Falling(display, apple, 0.25 + random.nextDouble() * 0.15));
    }

    private void moveApples() {
        Iterator<Falling> iterator = apples.iterator();
        while (iterator.hasNext()) {
            Falling falling = iterator.next();
            Display.ItemDisplay display = falling.entity();
            if (display.isRemoved()) {
                iterator.remove();
                continue;
            }
            double y = display.getY() - falling.speed() - display.tickCount * 0.02;
            BlockPos below = BlockPos.containing(display.getX(), y, display.getZ());
            if (solid(below) || display.tickCount > 60 || y < center.y - 4.0) {
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, falling.stack()), display.getX(),
                    Math.max(y, below.getY() + 1.0), display.getZ(), 5, 0.1, 0.05, 0.1, 0.08);
                if (level.getRandom().nextInt(6) == 0) {
                    level.playSound(null, below, SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 0.4F, 1.5F);
                }
                display.discard();
                iterator.remove();
                continue;
            }
            display.moveTo(display.getX(), y, display.getZ(), display.getYRot() + 12.0F, 0.0F);
        }
    }

    private void pulse() {
        AABB area = new AABB(center, center).inflate(RADIUS, 4.0, RADIUS);
        Player owner = level.getPlayerByUUID(caster);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (entity.distanceToSqr(center.x, entity.getY(), center.z) > RADIUS * RADIUS) {
                continue;
            }
            if (entity instanceof Player || entity instanceof TamableAnimal tamed && tamed.isTame()) {
                bless(entity);
            } else if (entity instanceof Enemy) {
                DamageSource source = owner != null ? level.damageSources().playerAttack(owner) : level.damageSources().magic();
                entity.hurt(source, MOB_DAMAGE);
            }
        }
    }

    private void bless(LivingEntity entity) {
        if (shielded.add(entity.getUUID())) {
            entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 3));
        }
        if (entity instanceof ServerPlayer player) {
            player.getFoodData().eat(4, 0.6F);
        }
    }
}
