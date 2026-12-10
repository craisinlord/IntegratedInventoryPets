package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.content.pet.PetFoodSource;
import com.craisinlord.integratedinventorypets.neoforge.IntegratedInventoryPetsConfig;
import com.craisinlord.integratedinventorypets.neoforge.registry.IntegratedInventoryPetsNeoforgeItems;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules;
import java.util.concurrent.ThreadLocalRandom;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Quaternionf;

public final class GregPetItem extends SkillPetItem {
    private static final String OVERCLOCK = "greg_overclock";
    private static final String AUTO_THROW_DISABLED = "greg_auto_throw_disabled";
    private static final String WRENCH_PROJECTILE = "integrated_inventory_pets_greg_wrench";
    private static final int PASSIVE_INTERVAL = 60;
    private static final int OVERCLOCK_COOLDOWN = 160;
    private static final int BOOST_TICKS = 100;
    private static final double PASSIVE_RANGE = 6.0;
    private static final double OVERCLOCK_RANGE = 8.0;
    private static final int WRENCH_COUNT = 8;
    private static final float DAMAGE_PERCENT = 0.025F;
    private static final Map<ServerLevel, Map<BlockPos, Long>> BOOSTED_MACHINES = new WeakHashMap<>();
    private static final Map<ServerLevel, Map<UUID, WrenchFlight>> WRENCHES = new WeakHashMap<>();
    private static final Field FURNACE_PROGRESS = furnaceProgressField();
    private static final EntityDataAccessor<Quaternionf> DISPLAY_ROTATION = displayRotationAccessor();

    private static final class WrenchFlight {
        private final Display.ItemDisplay display;
        private final UUID owner;
        private Vec3 pos;
        private final Vec3 velocity;
        private float spin;
        private int age;

        private WrenchFlight(Display.ItemDisplay display, UUID owner, Vec3 pos, Vec3 velocity, float spin) {
            this.display = display;
            this.owner = owner;
            this.pos = pos;
            this.velocity = velocity;
            this.spin = spin;
        }
    }

    public GregPetItem(Properties properties, PetFoodSource foodSource) {
        super(properties, "foods/greg", foodSource, 3);
    }

    public static void tickAll(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            tickBoostedMachines(level);
            tickWrenches(level);
        }
    }

    public static void clear() {
        BOOSTED_MACHINES.clear();
        WRENCHES.clear();
    }

    @Override
    public boolean isAvailable() {
        return IntegratedInventoryPetsConfig.gregPetEnabled();
    }

    @Override
    protected String disabledKey() {
        return "tooltip.integrated_inventory_pets.disabled.config";
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown() || !isAvailable()) {
            return super.use(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            boolean disabled = !autoThrowDisabled(stack);
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                if (disabled) {
                    tag.putBoolean(AUTO_THROW_DISABLED, true);
                } else {
                    tag.remove(AUTO_THROW_DISABLED);
                }
            });
            serverPlayer.displayClientMessage(Component.translatable(disabled
                ? "message.integrated_inventory_pets.greg.auto_throw_off"
                : "message.integrated_inventory_pets.greg.auto_throw_on"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static boolean autoThrowDisabled(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
            .contains(AUTO_THROW_DISABLED);
    }

    @Override
    protected void onActiveTick(ItemStack stack, ServerLevel level, Player player) {
        if (player.isSpectator() || autoThrowDisabled(stack) || level.getGameTime() % PASSIVE_INTERVAL != 0L) {
            return;
        }
        List<BlockEntity> machines = machines(level, player.blockPosition(), PASSIVE_RANGE);
        if (!machines.isEmpty()) {
            boostMachines(level, player, machines);
            for (BlockEntity machine : machines) {
                Vec3 from = player.position().add(0.0, player.getBbHeight() * 0.7, 0.0);
                wrench(level, player, from, Vec3.atCenterOf(machine.getBlockPos()).subtract(from));
            }
            return;
        }
        throwWrenches(level, player);
    }

    @Override
    protected boolean useSkill(ServerLevel level, ServerPlayer player, ItemStack stack, boolean sneaking) {
        if (!ready(player, OVERCLOCK)) {
            return false;
        }
        List<BlockEntity> machines = machines(level, player.blockPosition(), OVERCLOCK_RANGE);
        if (machines.isEmpty()) {
            throwWrenches(level, player);
        } else {
            boostMachines(level, player, machines);
            throwWrenchesAtMachines(level, player, machines);
        }
        cooldown(player, OVERCLOCK, OVERCLOCK_COOLDOWN);
        return true;
    }

    private static List<BlockEntity> machines(ServerLevel level, BlockPos center, double range) {
        int radius = (int) Math.ceil(range);
        List<BlockEntity> result = new ArrayList<>();
        BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius)).forEach(pos -> {
            if (!level.hasChunkAt(pos)) {
                return;
            }
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (center.distSqr(pos) <= range * range && isMachine(blockEntity)) {
                result.add(blockEntity);
            }
        });
        return result;
    }

    private static boolean isMachine(BlockEntity blockEntity) {
        if (blockEntity instanceof AbstractFurnaceBlockEntity) {
            return true;
        }
        return blockEntity != null && blockEntity.getClass().getName().startsWith("rearth.oritech.block.")
            && hasMachineProgress(blockEntity);
    }

    private static boolean hasMachineProgress(BlockEntity blockEntity) {
        try {
            Method recipe = blockEntity.getClass().getMethod("getCurrentRecipe");
            Method working = blockEntity.getClass().getMethod("isActivelyWorking");
            Method setProgress = blockEntity.getClass().getMethod("setProgress", int.class);
            return recipe.invoke(blockEntity) != null && Boolean.TRUE.equals(working.invoke(blockEntity)) && setProgress != null;
        } catch (ReflectiveOperationException exception) {
            return false;
        }
    }

    private static void boostMachines(ServerLevel level, Player player, List<BlockEntity> machines) {
        Map<BlockPos, Long> boosted = BOOSTED_MACHINES.computeIfAbsent(level, ignored -> new HashMap<>());
        long expires = level.getGameTime() + BOOST_TICKS;
        for (BlockEntity machine : machines) {
            boosted.merge(machine.getBlockPos().immutable(), expires, Math::max);
            Vec3 center = Vec3.atCenterOf(machine.getBlockPos());
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 6, 0.25, 0.25, 0.25, 0.05);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.45F, 1.6F);
    }

    private static void tickBoostedMachines(ServerLevel level) {
        Map<BlockPos, Long> boosted = BOOSTED_MACHINES.get(level);
        if (boosted == null) {
            return;
        }
        Iterator<Map.Entry<BlockPos, Long>> iterator = boosted.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockPos, Long> entry = iterator.next();
            BlockPos pos = entry.getKey();
            if (level.getGameTime() >= entry.getValue() || !level.hasChunkAt(pos)) {
                iterator.remove();
                continue;
            }
            BlockEntity machine = level.getBlockEntity(pos);
            if (!isMachine(machine)) {
                iterator.remove();
                continue;
            }
            if (machine instanceof AbstractFurnaceBlockEntity furnace) {
                if (level.getBlockState(pos).hasProperty(AbstractFurnaceBlock.LIT)
                    && level.getBlockState(pos).getValue(AbstractFurnaceBlock.LIT)) {
                    if (accelerateFurnace(furnace)) {
                        machine.setChanged();
                    }
                }
            } else if (accelerateOritech(machine)) {
                machine.setChanged();
            }
        }
        if (boosted.isEmpty()) {
            BOOSTED_MACHINES.remove(level);
        }
    }

    private static boolean accelerateFurnace(AbstractFurnaceBlockEntity furnace) {
        if (FURNACE_PROGRESS == null) {
            return false;
        }
        try {
            int progress = FURNACE_PROGRESS.getInt(furnace);
            if (progress > 0) {
                FURNACE_PROGRESS.setInt(furnace, progress + 1);
                return true;
            }
        } catch (IllegalAccessException ignored) {
        }
        return false;
    }

    private static boolean accelerateOritech(BlockEntity machine) {
        try {
            Method recipe = machine.getClass().getMethod("getCurrentRecipe");
            Object currentRecipe = recipe.invoke(machine);
            if (currentRecipe == null) {
                return false;
            }
            Method getProgress = machine.getClass().getMethod("getProgress");
            Method getDuration = machine.getClass().getMethod("getRecipeDuration");
            Method setProgress = machine.getClass().getMethod("setProgress", int.class);
            int duration = ((Number) getDuration.invoke(machine)).intValue();
            float progress = ((Number) getProgress.invoke(machine)).floatValue();
            if (duration > 0 && progress < 1.0F) {
                Field rawProgress = machine.getClass().getField("progress");
                setProgress.invoke(machine, rawProgress.getInt(machine) + 1);
                return true;
            }
        } catch (ReflectiveOperationException ignored) {
        }
        return false;
    }

    private static Field furnaceProgressField() {
        try {
            Field field = AbstractFurnaceBlockEntity.class.getDeclaredField("cookingProgress");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    private static void throwWrenches(ServerLevel level, Player player) {
        Vec3 center = player.getPosition(1.0F).add(0.0, player.getBbHeight() * 0.55, 0.0);
        for (int i = 0; i < WRENCH_COUNT; i++) {
            double angle = Math.PI * 2.0 * i / WRENCH_COUNT + player.getRandom().nextDouble() * 0.18;
            Vec3 direction = new Vec3(Math.cos(angle), (player.getRandom().nextDouble() - 0.5) * 0.35, Math.sin(angle)).normalize();
            wrench(level, player, center, direction);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.8F, 1.7F);
    }

    private static void throwWrenchesAtMachines(ServerLevel level, Player player, List<BlockEntity> machines) {
        Vec3 center = player.getPosition(1.0F).add(0.0, player.getBbHeight() * 0.55, 0.0);
        for (int i = 0; i < WRENCH_COUNT; i++) {
            Vec3 target = Vec3.atCenterOf(machines.get(i % machines.size()).getBlockPos());
            wrench(level, player, center, target.subtract(center));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.8F, 1.7F);
    }

    private static void wrench(ServerLevel level, Player owner, Vec3 origin, Vec3 direction) {
        Display.ItemDisplay projectile = EntityType.ITEM_DISPLAY.create(level);
        if (projectile == null) {
            return;
        }
        Vec3 velocity = direction.normalize().scale(0.9);
        projectile.moveTo(origin.x, origin.y, origin.z, 0.0F, 0.0F);
        projectile.addTag(WRENCH_PROJECTILE);
        CompoundTag tag = projectile.saveWithoutId(new CompoundTag());
        tag.put("item", new ItemStack(IntegratedInventoryPetsNeoforgeItems.GREG_WRENCH.get()).save(level.registryAccess()));
        tag.putString("item_display", "fixed");
        tag.putString("billboard", "center");
        tag.putInt("teleport_duration", 1);
        tag.putInt(Display.TAG_TRANSFORMATION_INTERPOLATION_DURATION, 1);
        tag.put("transformation", wrenchTransform(0.0F));
        projectile.load(tag);
        if (level.addFreshEntity(projectile)) {
            WRENCHES.computeIfAbsent(level, ignored -> new HashMap<>()).put(projectile.getUUID(),
                new WrenchFlight(projectile, owner.getUUID(), origin, velocity, ThreadLocalRandom.current().nextFloat() * 360.0F));
        }
    }

    private static CompoundTag wrenchTransform(float spin) {
        CompoundTag transform = new CompoundTag();
        transform.put("left_rotation", floats(0.0F, 0.0F, (float) Math.sin(Math.toRadians(spin) * 0.5), (float) Math.cos(Math.toRadians(spin) * 0.5)));
        transform.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
        transform.put("translation", floats(0.0F, 0.0F, 0.0F));
        transform.put("scale", floats(0.65F, 0.65F, 0.65F));
        return transform;
    }

    @SuppressWarnings("unchecked")
    private static EntityDataAccessor<Quaternionf> displayRotationAccessor() {
        try {
            Field field = Display.class.getDeclaredField("DATA_LEFT_ROTATION_ID");
            field.setAccessible(true);
            return (EntityDataAccessor<Quaternionf>) field.get(null);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) {
            list.add(FloatTag.valueOf(value));
        }
        return list;
    }

    private static ItemParticleOption wrenchParticle() {
        return new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(IntegratedInventoryPetsNeoforgeItems.GREG_WRENCH.get()));
    }

    private static void tickWrenches(ServerLevel level) {
        Map<UUID, WrenchFlight> wrenches = WRENCHES.get(level);
        if (wrenches == null) {
            return;
        }
        Iterator<Map.Entry<UUID, WrenchFlight>> iterator = wrenches.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, WrenchFlight> entry = iterator.next();
            WrenchFlight shot = entry.getValue();
            Player player = level.getPlayerByUUID(shot.owner);
            if (player == null || !shot.display.isAlive() || shot.age++ >= 40) {
                shot.display.discard();
                iterator.remove();
                continue;
            }
            Vec3 from = shot.pos;
            Vec3 to = from.add(shot.velocity);
            BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shot.display));
            if (block.getType() != HitResult.Type.MISS) {
                impact(level, block.getLocation());
                shot.display.discard();
                iterator.remove();
                continue;
            }
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, shot.display, from, to, new AABB(from, to).inflate(0.35),
                candidate -> candidate instanceof Enemy && candidate.isAlive() && !candidate.isAlliedTo(player) && !PetRules.isBoss(candidate));
            if (hit != null && hit.getEntity() instanceof LivingEntity target) {
                float damage = Math.max(1.0F, target.getMaxHealth() * DAMAGE_PERCENT);
                target.hurt(level.damageSources().thrown(shot.display, player), damage);
                impact(level, hit.getLocation());
                shot.display.discard();
                iterator.remove();
                continue;
            }
            shot.pos = to;
            shot.spin = (shot.spin + 42.0F) % 360.0F;
            shot.display.moveTo(to.x, to.y, to.z, 0.0F, 0.0F);
            if (DISPLAY_ROTATION != null) {
                shot.display.getEntityData().set(DISPLAY_ROTATION, new Quaternionf().rotationZ((float) Math.toRadians(shot.spin)));
            }
            level.sendParticles(wrenchParticle(), to.x, to.y, to.z, 5, 0.06, 0.06, 0.06, 0.025);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 3, 0.05, 0.05, 0.05, 0.03);
        }
        if (wrenches.isEmpty()) {
            WRENCHES.remove(level);
        }
    }

    private static void impact(ServerLevel level, Vec3 position) {
        level.sendParticles(ParticleTypes.CRIT, position.x, position.y, position.z, 5, 0.15, 0.15, 0.15, 0.1);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, position.x, position.y, position.z, 8, 0.2, 0.2, 0.2, 0.05);
    }
}
