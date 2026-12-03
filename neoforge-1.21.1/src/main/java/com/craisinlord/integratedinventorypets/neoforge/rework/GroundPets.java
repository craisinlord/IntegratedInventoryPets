package com.craisinlord.integratedinventorypets.neoforge.rework;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import com.craisinlord.integratedinventorypets.neoforge.rework.PetRules.Pet;
import com.inventorypets.init.ModSoundEvents;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

final class GroundPets {
    static final String ROCK = IntegratedInventoryPets.MODID + ".rock_chunk";
    private static final String WALL_COOLDOWN = "dirt_wall_cooldown";
    private static final String ROCKSLIDE_COOLDOWN = "rockslide_cooldown";
    private static final ResourceLocation FOOTING = ResourceLocation.fromNamespaceAndPath(IntegratedInventoryPets.MODID, "cobblestone_pet_footing");
    private static final int WALL_TICKS = 200;
    private static final int WALL_COOLDOWN_TICKS = 400;
    private static final int ROCKSLIDE_COOLDOWN_TICKS = 300;
    private static final int ROCK_COUNT = 7;
    private static final float ROCK_DAMAGE = 5.0F;
    private static final float RIVAL_BONUS = 1.25F;
    private static final List<Wall> WALLS = new ArrayList<>();

    private record Wall(ResourceKey<Level> level, List<BlockPos> blocks, long until) {
    }

    private GroundPets() {
    }

    static void register(IEventBus bus) {
        PetAbilities.on(bus, EventPriority.NORMAL, PlayerTickEvent.Post.class, GroundPets::onPlayerTick);
        PetAbilities.on(bus, EventPriority.NORMAL, PlayerInteractEvent.RightClickItem.class, GroundPets::onRightClickItem);
        PetAbilities.on(bus, EventPriority.NORMAL, ProjectileImpactEvent.class, GroundPets::onProjectileImpact);
        PetAbilities.on(bus, EventPriority.NORMAL, LivingIncomingDamageEvent.class, GroundPets::onIncomingDamage);
        bus.addListener(ServerTickEvent.Post.class, event -> tickWalls(event.getServer(), false));
        bus.addListener(ServerStoppingEvent.class, event -> tickWalls(event.getServer(), true));
    }

    static void clear() {
        WALLS.clear();
    }

    private static boolean naturalGround(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Tags.Blocks.GRAVELS) || state.is(Blocks.FARMLAND)
                || state.is(Blocks.DIRT_PATH);
    }

    private static boolean stoneGround(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER) || state.is(Tags.Blocks.COBBLESTONES)
                || state.is(Tags.Blocks.STONES) || state.is(BlockTags.STONE_BRICKS) || state.is(Blocks.SMOOTH_STONE)
                || state.is(Blocks.POLISHED_DEEPSLATE) || state.is(Blocks.DEEPSLATE_BRICKS) || state.is(Blocks.DEEPSLATE_TILES);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        BlockState under = player.getBlockStateOn();
        if (Pet.DIRT.active(player)) {
            if (player.onGround() && naturalGround(under)) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 1, true, false));
            }
            if (player.tickCount % 20 == 0) growCrops(player);
        }
        AttributeInstance knockback = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        boolean footing = Pet.COBBLESTONE.active(player) && player.onGround() && stoneGround(under);
        if (footing) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, true, false));
        }
        if (knockback != null) {
            if (footing && !knockback.hasModifier(FOOTING)) {
                knockback.addTransientModifier(new AttributeModifier(FOOTING, 1.0, AttributeModifier.Operation.ADD_VALUE));
            } else if (!footing && knockback.hasModifier(FOOTING)) {
                knockback.removeModifier(FOOTING);
            }
        }
    }

    private static void growCrops(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        RandomSource random = player.getRandom();
        BlockPos origin = player.blockPosition();
        for (int i = 0; i < 3; i++) {
            BlockPos pos = origin.offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
            BlockState state = level.getBlockState(pos);
            if ((state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS)) && state.isRandomlyTicking()) {
                state.randomTick(level, pos, random);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.0);
            }
        }
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        boolean dirt = Pet.DIRT.is(stack);
        boolean cobble = Pet.COBBLESTONE.is(stack);
        if (!dirt && !cobble) return;
        if ((dirt ? Pet.DIRT : Pet.COBBLESTONE).disabled()) return;
        PetAbilities.cancel(event);
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        if (!(dirt ? Pet.DIRT : Pet.COBBLESTONE).awake(stack) && !player.isCreative()) return;
        if (dirt) {
            earthenWall(serverPlayer, stack);
        } else {
            rockslide(serverPlayer, stack);
        }
    }

    private static void earthenWall(ServerPlayer player, ItemStack stack) {
        if (PetRules.recharging(player, WALL_COOLDOWN)) return;
        ServerLevel level = player.serverLevel();
        Direction facing = player.getDirection();
        Direction side = facing.getClockWise();
        BlockPos center = player.blockPosition().relative(facing, 2);
        List<BlockPos> placed = new ArrayList<>();
        for (int across = -1; across <= 1; across++) {
            for (int up = 0; up <= 2; up++) {
                BlockPos pos = center.relative(side, across).above(up);
                if (!level.getBlockState(pos).canBeReplaced()) continue;
                if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) continue;
                if (level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 3)) {
                    placed.add(pos);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.05);
                }
            }
        }
        if (placed.isEmpty()) return;
        WALLS.add(new Wall(level.dimension(), placed, level.getGameTime() + WALL_TICKS));
        level.playSound(null, center, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.PLAYERS, 1.2F, 0.7F);
        level.playSound(null, center, ModSoundEvents.dirt.get(), SoundSource.PLAYERS, 0.4F, 1.0F);
        PetRules.start(player, WALL_COOLDOWN, WALL_COOLDOWN_TICKS);
        PetRules.feedCost(player, stack);
    }

    private static void tickWalls(MinecraftServer server, boolean all) {
        Iterator<Wall> iterator = WALLS.iterator();
        while (iterator.hasNext()) {
            Wall wall = iterator.next();
            ServerLevel level = server.getLevel(wall.level());
            if (level == null) {
                iterator.remove();
                continue;
            }
            if (!all && level.getGameTime() < wall.until()) continue;
            iterator.remove();
            for (BlockPos pos : wall.blocks()) {
                if (level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.DIRT)) {
                    level.destroyBlock(pos, false);
                }
            }
        }
    }

    private static void rockslide(ServerPlayer player, ItemStack stack) {
        if (PetRules.recharging(player, ROCKSLIDE_COOLDOWN)) return;
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < ROCK_COUNT; i++) {
            Snowball rock = new Snowball(level, player);
            rock.setItem(new ItemStack(Items.COBBLESTONE));
            rock.addTag(ROCK);
            float spread = (i - (ROCK_COUNT - 1) / 2.0F) * 8.0F;
            rock.shootFromRotation(player, player.getXRot(), player.getYRot() + spread, 0.0F, 1.4F, 3.0F);
            level.addFreshEntity(rock);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DRIPSTONE_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
        PetRules.start(player, ROCKSLIDE_COOLDOWN, ROCKSLIDE_COOLDOWN_TICKS);
        PetRules.feedCost(player, stack);
    }

    private static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide || !projectile.getTags().contains(ROCK)) return;
        ServerLevel level = (ServerLevel) projectile.level();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()),
                projectile.getX(), projectile.getY(), projectile.getZ(), 10, 0.2, 0.2, 0.2, 0.1);
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)) return;
        if (target == projectile.getOwner()) {
            event.setCanceled(true);
            return;
        }
        target.hurt(level.damageSources().thrown(projectile, projectile.getOwner()), ROCK_DAMAGE);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1));
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.STONE_HIT, SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim) || !(event.getSource().getEntity() instanceof Player attacker) || attacker == victim) return;
        boolean rivals = Pet.DIRT.active(attacker) && Pet.COBBLESTONE.active(victim) || Pet.COBBLESTONE.active(attacker) && Pet.DIRT.active(victim);
        if (rivals) event.setAmount(event.getAmount() * RIVAL_BONUS);
    }
}
