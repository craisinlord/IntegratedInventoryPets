package com.craisinlord.integratedinventorypets.neoforge.dev;

import com.mojang.logging.LogUtils;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.slf4j.Logger;

@EventBusSubscriber(modid = "integrated_inventory_pets", value = Dist.CLIENT)
public final class PetShowcase {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TRIGGER = "iip_showcase", WORLD = "iip_showcase", ARENA_FILE = "iip_arena.txt", PREFIX = "iips_";
    private static final float YAW = 90.0F;
    private static final int RADIUS = 16;
    static final String[] PETS = {"pet_apple_cow", "pet_fairie", "pet_leafy", "pet_magnet", "pet_lucky_block", "pet_monolith",
        "pet_dimensional_door", "pet_tremorsaurus", "pet_tremorzilla", "pet_deep_one", "pet_mussel", "pet_raycat", "pet_darkness",
        "pet_vesper", "pet_caramel_cube", "pet_rainbow_ant"};

    enum Hud { NONE, CHAT, EFFECTS, FULL }

    private static Boolean enabled;
    private static boolean worldRequested;
    private static int phase, wait;
    private static volatile boolean arenaReady;
    static double ax, ay, az;
    private static List<Scene> scenes;
    private static int sceneIndex = -1, stepIndex, stepAge;

    static float holdYaw = YAW, holdPitch;
    static boolean hold = true, freeze = true, hideHand;
    static Hud hud = Hud.NONE;
    private static Marker camera;
    private static int frames;
    private static Vec3 camPos, camLook;

    private PetShowcase() {
    }

    interface Step {
        boolean tick(Minecraft mc, MinecraftServer server, int age);
    }

    static final class Scene {
        final String name;
        final List<Step> steps = new ArrayList<>();

        Scene(String name) {
            this.name = name;
        }

        Scene step(Step step) {
            steps.add(step);
            return this;
        }

        Scene run(Runnable r) {
            return step((mc, s, a) -> {
                r.run();
                return true;
            });
        }

        Scene srv(Consumer<ServerPlayer> c) {
            return step((mc, s, a) -> {
                s.execute(() -> {
                    ServerPlayer p = player(s);
                    if (p != null) {
                        try {
                            c.accept(p);
                        } catch (RuntimeException e) {
                            LOGGER.error("Showcase server step failed in {}", name, e);
                        }
                    }
                });
                return true;
            });
        }

        Scene cmd(String... commands) {
            return step((mc, s, a) -> {
                s.execute(() -> {
                    for (String c : commands) {
                        command(s, c);
                    }
                });
                return true;
            });
        }

        Scene wait(int ticks) {
            return step((mc, s, a) -> a >= ticks);
        }

        Scene until(BooleanSupplier condition, int timeout) {
            return step((mc, s, a) -> {
                if (condition.getAsBoolean()) {
                    return true;
                }
                if (a >= timeout) {
                    LOGGER.warn("Showcase {}: wait timed out after {} ticks", name, a);
                    return true;
                }
                return false;
            });
        }

        Scene shot(String file) {
            int[] mark = {-1};
            return step((mc, s, a) -> {
                if (mark[0] < 0) {
                    mark[0] = frames;
                    return false;
                }
                if (frames < mark[0] + 3) {
                    return false;
                }
                mark[0] = -1;
                Screenshot.grab(mc.gameDirectory, PREFIX + file + ".png", mc.getMainRenderTarget(), message -> {
                });
                LOGGER.info("Showcase shot {}", file);
                return true;
            });
        }

        Scene cam(double r, double u, double f, double lr, double lu, double lf) {
            return run(() -> {
                camPos = local(r, u, f);
                camLook = local(lr, lu, lf);
            });
        }

        Scene camRel(double back, double up, double side, double ahead) {
            return run(() -> {
                Player p = Minecraft.getInstance().player;
                double yaw = Math.toRadians(holdYaw);
                Vec3 fwd = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
                Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
                Vec3 base = p.position().add(0.0, 1.0, 0.0);
                camPos = base.subtract(fwd.scale(back)).add(0.0, up, 0.0).add(right.scale(side));
                camLook = base.add(fwd.scale(ahead));
            });
        }

        Scene noCam() {
            return run(() -> camPos = null);
        }

        Scene view(float yaw, float pitch) {
            return run(() -> {
                holdYaw = yaw;
                holdPitch = pitch;
            });
        }

        Scene hud(Hud h) {
            return run(() -> hud = h);
        }

        Scene use(boolean sneak) {
            return run(() -> Minecraft.getInstance().player.swing(InteractionHand.MAIN_HAND)).srv(p -> {
                p.setYRot(holdYaw);
                p.setYHeadRot(holdYaw);
                p.setXRot(holdPitch);
                p.getInventory().selected = 0;
                p.setShiftKeyDown(sneak);
                var result = p.gameMode.useItem(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
                p.setShiftKeyDown(false);
                LOGGER.info("Showcase {} used {} sneak={} -> {}", name, p.getMainHandItem(), sneak, result);
            });
        }

        Scene setup(GameType mode, int time, String... hotbar) {
            run(() -> {
                camPos = null;
                hold = true;
                freeze = true;
                hideHand = false;
                hud = Hud.NONE;
                holdYaw = YAW;
                holdPitch = 0.0F;
                Minecraft mc = Minecraft.getInstance();
                mc.gui.getChat().clearMessages(false);
                mc.options.fov().set(70);
                mc.player.getInventory().selected = 0;
            });
            srv(p -> {
                MinecraftServer s = p.server;
                if (p.level() != s.overworld()) {
                    p.teleportTo(s.overworld(), ax + 0.5, ay, az + 0.5, YAW, 0.0F);
                }
                clearEntities(s.overworld());
                resetArena(s);
                command(s, "clear @a");
                command(s, "effect clear @a");
                command(s, "gamemode " + mode.getName() + " @a");
                command(s, "time set " + time);
                command(s, "weather clear");
                command(s, "team add iips");
                command(s, "team modify iips nametagVisibility never");
                command(s, "team join iips @a");
                command(s, "attribute @a minecraft:generic.max_health base set 20");
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                for (int i = 0; i < hotbar.length; i++) {
                    command(s, "item replace entity @a hotbar." + i + " with " + hotbar[i]);
                }
                p.getInventory().selected = 0;
                p.setHealth(p.getMaxHealth());
                p.getFoodData().setFoodLevel(20);
                p.setDeltaMovement(Vec3.ZERO);
                p.connection.teleport(ax + 0.5, ay, az + 0.5, YAW, 0.0F);
            });
            return wait(6);
        }

        Scene mob(String type, double r, double f, boolean ai, double health) {
            return mob(type, r, f, ai, health, "");
        }

        Scene mob(String type, double r, double f, boolean ai, double health, String extra) {
            return step((mc, s, a) -> {
                Vec3 at = local(r, 0, f);
                Vec3 player = local(0, 0, 0);
                float yaw = (float) Math.toDegrees(Math.atan2(-(player.x - at.x), player.z - at.z));
                String nbt = String.format(Locale.ROOT, "{%sPersistenceRequired:1b,Tags:[\"iips\"],Rotation:[%.1ff,0f],Health:%.1ff,attributes:[{id:\"minecraft:generic.max_health\",base:%.1fd}]%s%s}",
                    ai ? "" : "NoAI:1b,", yaw, health, health, gear(type), extra);
                String c = String.format(Locale.ROOT, "summon %s %.3f %.3f %.3f %s", type, at.x, at.y, at.z, nbt);
                s.execute(() -> command(s, c));
                return true;
            });
        }
    }

    static String gear(String type) {
        return switch (type) {
            case "minecraft:vindicator" -> ",HandItems:[{id:\"minecraft:iron_axe\",count:1},{}]";
            case "minecraft:pillager" -> ",HandItems:[{id:\"minecraft:crossbow\",count:1},{}]";
            case "minecraft:zombie" -> ",ArmorItems:[{},{},{id:\"minecraft:iron_chestplate\",count:1},{id:\"minecraft:iron_helmet\",count:1}]";
            case "minecraft:skeleton" -> ",HandItems:[{id:\"minecraft:bow\",count:1},{}],ArmorItems:[{},{},{},{id:\"minecraft:chainmail_helmet\",count:1}]";
            case "minecraft:stray" -> ",HandItems:[{id:\"minecraft:bow\",count:1},{}],ArmorItems:[{},{},{},{id:\"minecraft:leather_helmet\",count:1}]";
            case "minecraft:husk" -> ",ArmorItems:[{},{},{},{id:\"minecraft:golden_helmet\",count:1}]";
            default -> "";
        };
    }

    static ServerPlayer player(MinecraftServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        return players.isEmpty() ? null : players.get(0);
    }

    static void command(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput().withPermission(4), command);
    }

    static Vec3 local(double r, double u, double f) {
        double yaw = Math.toRadians(YAW);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        return new Vec3(ax + 0.5 + rx * r + fx * f, ay + u, az + 0.5 + rz * r + fz * f);
    }

    static BlockPos block(int r, int u, int f) {
        Vec3 v = local(r, u, f);
        return BlockPos.containing(v.x, v.y, v.z);
    }

    static String fill(int r1, int u1, int f1, int r2, int u2, int f2, String block) {
        BlockPos a = block(r1, u1, f1), b = block(r2, u2, f2);
        return String.format(Locale.ROOT, "fill %d %d %d %d %d %d %s", a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ(), block);
    }

    static String set(int r, int u, int f, String block) {
        BlockPos a = block(r, u, f);
        return String.format(Locale.ROOT, "setblock %d %d %d %s", a.getX(), a.getY(), a.getZ(), block);
    }

    static boolean enabled(Minecraft mc) {
        if (enabled == null) {
            enabled = new File(mc.gameDirectory, TRIGGER).isFile();
        }
        return enabled;
    }

    @SubscribeEvent
    static void onGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (!Boolean.TRUE.equals(enabled) || phase < 3) {
            return;
        }
        switch (hud) {
            case NONE -> event.setCanceled(true);
            case CHAT -> event.setCanceled(!event.getName().equals(VanillaGuiLayers.CHAT));
            case EFFECTS -> event.setCanceled(!event.getName().equals(VanillaGuiLayers.EFFECTS));
            case FULL -> {
            }
        }
    }

    @SubscribeEvent
    static void onNameTag(RenderNameTagEvent event) {
        if (Boolean.TRUE.equals(enabled) && event.getEntity() instanceof Player) {
            event.setCanRender(TriState.FALSE);
        }
    }

    @SubscribeEvent
    static void onFrame(RenderFrameEvent.Post event) {
        frames++;
    }

    @SubscribeEvent
    static void onHand(RenderHandEvent event) {
        if (Boolean.TRUE.equals(enabled) && (camPos != null || hideHand)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!enabled(mc)) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        mc.getToasts().clear();
        if (mc.level != null && mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) {
            mc.setScreen(null);
        }
        if (mc.level == null || mc.player == null) {
            if (!worldRequested && mc.screen instanceof TitleScreen) {
                worldRequested = true;
                org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1920, 1080);
                if (new File(mc.gameDirectory, "saves/" + WORLD + "/level.dat").isFile()) {
                    mc.createWorldOpenFlows().openWorld(WORLD, () -> {
                    });
                } else {
                    createWorld(mc);
                }
            }
            return;
        }
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        switch (phase) {
            case 0 -> {
                server.execute(() -> {
                    for (String c : new String[]{"gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "weather clear",
                        "gamerule doMobSpawning false", "gamerule randomTickSpeed 0", "gamerule doEntityDrops false", "gamerule doFireTick false",
                        "gamerule doMobLoot false", "gamerule sendCommandFeedback false", "gamerule showDeathMessages false",
                        "gamerule doImmediateRespawn true", "gamerule mobGriefing false", "difficulty easy", "time set 4000"}) {
                        command(server, c);
                    }
                });
                File file = new File(mc.gameDirectory, ARENA_FILE);
                if (file.isFile()) {
                    try {
                        String[] p = Files.readString(file.toPath()).trim().split(" ");
                        ax = Double.parseDouble(p[0]);
                        ay = Double.parseDouble(p[1]);
                        az = Double.parseDouble(p[2]);
                        arenaReady = true;
                        wait = 120;
                    } catch (Exception e) {
                        LOGGER.error("Showcase: bad arena file", e);
                    }
                }
                if (!arenaReady) {
                    wait = 260;
                    server.execute(() -> buildArena(server, file));
                }
                phase = 1;
            }
            case 1 -> {
                if (!arenaReady) {
                    return;
                }
                server.execute(() -> {
                    ServerPlayer p = player(server);
                    if (p != null) {
                        p.teleportTo(server.overworld(), ax + 0.5, ay, az + 0.5, YAW, 0.0F);
                    }
                });
                phase = 2;
            }
            case 2 -> {
                holdPlayer(mc);
                if (--wait > 0) {
                    return;
                }
                scenes = filter(mc, Scenes.build());
                LOGGER.info("Showcase: {} scenes", scenes.size());
                phase = 3;
            }
            default -> runScenes(mc, server);
        }
    }

    private static void runScenes(Minecraft mc, MinecraftServer server) {
        if (sceneIndex < 0) {
            sceneIndex = 0;
            stepIndex = 0;
            stepAge = 0;
        }
        if (sceneIndex >= scenes.size()) {
            LOGGER.info("Showcase finished");
            phase = 99;
            mc.setCameraEntity(mc.player);
            mc.stop();
            return;
        }
        Scene scene = scenes.get(sceneIndex);
        for (int guard = 0; guard < 64; guard++) {
            if (stepIndex >= scene.steps.size()) {
                LOGGER.info("Showcase scene {} done", scene.name);
                sceneIndex++;
                stepIndex = 0;
                stepAge = 0;
                break;
            }
            boolean done;
            try {
                done = scene.steps.get(stepIndex).tick(mc, server, stepAge);
            } catch (RuntimeException e) {
                LOGGER.error("Showcase step failed in {}", scene.name, e);
                done = true;
            }
            if (!done) {
                stepAge++;
                break;
            }
            stepIndex++;
            stepAge = 0;
        }
        holdPlayer(mc);
        applyCamera(mc);
    }

    private static void applyCamera(Minecraft mc) {
        if (camPos == null) {
            if (mc.getCameraEntity() != mc.player) {
                mc.setCameraEntity(mc.player);
            }
            return;
        }
        if (camera == null || camera.level() != mc.level) {
            camera = new Marker(EntityType.MARKER, mc.level);
        }
        Vec3 d = camLook.subtract(camPos);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        camera.setPos(camPos.x, camPos.y, camPos.z);
        camera.xo = camPos.x;
        camera.yo = camPos.y;
        camera.zo = camPos.z;
        camera.xOld = camPos.x;
        camera.yOld = camPos.y;
        camera.zOld = camPos.z;
        camera.setYRot(yaw);
        camera.yRotO = yaw;
        camera.setXRot(pitch);
        camera.xRotO = pitch;
        if (mc.getCameraEntity() != camera) {
            mc.setCameraEntity(camera);
        }
    }

    private static void holdPlayer(Minecraft mc) {
        if (!hold) {
            return;
        }
        var p = mc.player;
        p.setYRot(holdYaw);
        p.yRotO = holdYaw;
        p.setXRot(holdPitch);
        p.xRotO = holdPitch;
        p.xBob = holdPitch;
        p.xBobO = holdPitch;
        p.yBob = holdYaw;
        p.yBobO = holdYaw;
        p.yHeadRot = holdYaw;
        p.yHeadRotO = holdYaw;
        p.yBodyRot = holdYaw;
        p.yBodyRotO = holdYaw;
        if (freeze) {
            p.setDeltaMovement(Vec3.ZERO);
        }
    }

    static void clearEntities(ServerLevel level) {
        List<Entity> all = new ArrayList<>();
        level.getAllEntities().forEach(all::add);
        for (Entity e : all) {
            if (!(e instanceof Player) && e.distanceToSqr(ax, ay, az) < 96 * 96) {
                e.discard();
            }
        }
    }

    static void resetArena(MinecraftServer server) {
        int x = (int) ax, y = (int) ay, z = (int) az;
        for (int dz = -RADIUS; dz <= RADIUS; dz++) {
            int half = (int) Math.floor(Math.sqrt(RADIUS * RADIUS - dz * dz));
            command(server, String.format(Locale.ROOT, "fill %d %d %d %d %d %d air", x - half, y, z + dz, x + half, y + 24, z + dz));
            command(server, String.format(Locale.ROOT, "fill %d %d %d %d %d %d dirt", x - half, y - 6, z + dz, x + half, y - 2, z + dz));
            command(server, String.format(Locale.ROOT, "fill %d %d %d %d %d %d grass_block", x - half, y - 1, z + dz, x + half, y - 1, z + dz));
        }
        ServerLevel level = server.overworld();
        RandomSource rand = RandomSource.create(7L);
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (dx * dx + dz * dz > RADIUS * RADIUS || rand.nextFloat() > 0.35F) {
                    continue;
                }
                var state = Blocks.PINK_PETALS.defaultBlockState()
                    .setValue(PinkPetalsBlock.AMOUNT, 1 + rand.nextInt(4))
                    .setValue(PinkPetalsBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(rand));
                level.setBlock(new BlockPos(x + dx, y, z + dz), state, 2);
            }
        }
    }

    private static void createWorld(Minecraft mc) {
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.EASY, true,
            new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261206L, false, false),
            registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL)
                .value().createWorldDimensions(),
            mc.screen);
    }

    private static void buildArena(MinecraftServer server, File file) {
        ServerLevel level = server.overworld();
        var generator = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        List<ResourceKey<Biome>> wanted = List.of(Biomes.CHERRY_GROVE, Biomes.MEADOW, Biomes.FLOWER_FOREST, Biomes.SUNFLOWER_PLAINS, Biomes.PLAINS);
        int[] best = null;
        int bestRank = wanted.size();
        int sx = level.getSharedSpawnPos().getX(), sz = level.getSharedSpawnPos().getZ();
        search:
        for (int ring = 0; ring <= 60; ring++) {
            for (int i = -ring; i <= ring; i++) {
                for (int[] d : new int[][]{{i, -ring}, {i, ring}, {-ring, i}, {ring, i}}) {
                    if (ring > 0 && Math.abs(d[0]) != ring && Math.abs(d[1]) != ring) {
                        continue;
                    }
                    int x = sx + d[0] * 40, z = sz + d[1] * 40;
                    Holder<Biome> biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(80), QuartPos.fromBlock(z), random.sampler());
                    int rank = -1;
                    for (int k = 0; k < bestRank; k++) {
                        if (biome.is(wanted.get(k))) {
                            rank = k;
                        }
                    }
                    if (rank < 0) {
                        continue;
                    }
                    int h = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
                    if (h < 64 || generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, random) != h) {
                        continue;
                    }
                    boolean flat = true;
                    for (int a = 0; a < 16 && flat; a++) {
                        double ang = a * Math.PI / 8;
                        int px = x + (int) Math.round(Math.cos(ang) * RADIUS), pz = z + (int) Math.round(Math.sin(ang) * RADIUS);
                        int ph = generator.getBaseHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
                        int pw = generator.getBaseHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG, level, random);
                        flat = Math.abs(ph - h) <= 3 && pw == ph;
                    }
                    if (!flat) {
                        continue;
                    }
                    best = new int[]{x, h, z};
                    bestRank = rank;
                    LOGGER.info("Showcase: candidate {} at {} {} {}", wanted.get(rank).location(), x, h, z);
                    if (rank <= 1) {
                        break search;
                    }
                }
            }
        }
        if (best == null) {
            best = new int[]{sx, generator.getBaseHeight(sx, sz, Heightmap.Types.WORLD_SURFACE_WG, level, random), sz};
        }
        int x = best[0], z = best[2];
        for (int cx = (x - RADIUS - 16) >> 4; cx <= (x + RADIUS + 16) >> 4; cx++) {
            for (int cz = (z - RADIUS - 16) >> 4; cz <= (z + RADIUS + 16) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        ax = x;
        ay = top;
        az = z;
        resetArena(server);
        command(server, String.format(Locale.ROOT, "setworldspawn %d %d %d", x, top, z));
        try {
            Files.writeString(file.toPath(), String.format(Locale.ROOT, "%d %d %d", x, top, z));
        } catch (java.io.IOException e) {
            LOGGER.error("Showcase: couldn't save the arena", e);
        }
        LOGGER.info("Showcase arena at {} {} {}", x, top, z);
        arenaReady = true;
    }

    private static List<Scene> filter(Minecraft mc, List<Scene> all) {
        List<String> keep = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(new File(mc.gameDirectory, TRIGGER).toPath())) {
                if (!line.isBlank()) {
                    keep.add(line.trim());
                }
            }
        } catch (java.io.IOException ignored) {
        }
        if (keep.isEmpty()) {
            return all;
        }
        List<Scene> result = new ArrayList<>();
        for (Scene s : all) {
            if (keep.stream().anyMatch(s.name::contains)) {
                result.add(s);
            }
        }
        return result;
    }

    static ItemStack pet(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("integrated_inventory_pets", id)));
    }

    static String petId(String id) {
        return "integrated_inventory_pets:" + id;
    }

    static float customFloat(ItemStack stack, String key) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getFloat(key);
    }

    static void arrowsAt(ServerPlayer p, Player owner, double fromR, double fromU, double fromF, double speed) {
        ServerLevel level = p.serverLevel();
        Vec3 from = local(fromR, fromU, fromF);
        Vec3 to = p.position().add(0.0, 1.1, 0.0);
        Vec3 d = to.subtract(from).normalize();
        Arrow arrow = owner == null ? new Arrow(EntityType.ARROW, level) : new Arrow(level, owner, new ItemStack(Items.ARROW), null);
        arrow.setPos(from.x, from.y, from.z);
        arrow.shoot(d.x, d.y + 0.03, d.z, (float) speed, 0.0F);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        level.addFreshEntity(arrow);
    }

    static void shootAt(ServerPlayer p, LivingEntity target, double speed) {
        ServerLevel level = p.serverLevel();
        Vec3 from = p.getEyePosition().add(0.0, -0.2, 0.0);
        Vec3 d = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0).subtract(from).normalize();
        Arrow arrow = new Arrow(level, p, new ItemStack(Items.ARROW), null);
        arrow.setPos(from.x + d.x, from.y + d.y, from.z + d.z);
        arrow.shoot(d.x, d.y, d.z, (float) speed, 0.0F);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        level.addFreshEntity(arrow);
    }

    static List<LivingEntity> tagged(ServerLevel level) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(ax - 40, ay - 20, az - 40, ax + 40, ay + 40, az + 40),
            e -> e.getTags().contains("iips"));
    }

    static void feedSugar(ServerPlayer p) {
        ItemStack ant = p.getInventory().getItem(0);
        ItemStack sugar = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("antarchy", "rainbow_sugar")), 4);
        var slot = p.inventoryMenu.getSlot(36);
        boolean handled = ant.getItem().overrideOtherStackedOnMe(ant, sugar, slot, ClickAction.PRIMARY, p, SlotAccess.NULL);
        LOGGER.info("Showcase rainbow sugar handled={} data={}", handled, ant.get(DataComponents.CUSTOM_DATA));
    }

    static final class Card extends Screen {
        private final ItemStack stack;

        Card(ItemStack stack) {
            super(Component.empty());
            this.stack = stack;
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            super.render(g, mouseX, mouseY, partialTick);
            List<Component> lines = getTooltipFromItem(minecraft, stack);
            int w = 0;
            for (Component line : lines) {
                w = Math.max(w, font.width(line));
            }
            int h = lines.size() * 10 + 2;
            int icon = 48;
            int total = icon + 16 + h;
            int top = (height - total) / 2;
            int cx = width / 2;
            g.pose().pushPose();
            g.pose().translate(cx - icon / 2.0F, top, 0.0F);
            g.pose().scale(3.0F, 3.0F, 1.0F);
            g.renderItem(stack, 0, 0);
            g.pose().popPose();
            g.renderTooltip(font, lines, stack.getTooltipImage(), stack, cx - w / 2 - 12, top + icon + 16 + 12);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        static int bestScale(Minecraft mc, ItemStack stack) {
            List<Component> lines = Screen.getTooltipFromItem(mc, stack);
            int w = 0;
            for (Component line : lines) {
                w = Math.max(w, mc.font.width(line));
            }
            int h = 48 + 16 + lines.size() * 10 + 2;
            int width = mc.getWindow().getWidth(), height = mc.getWindow().getHeight();
            for (int g = 6; g > 1; g--) {
                if ((w + 24) * g <= width * 0.94 && (h + 16) * g <= height * 0.94) {
                    return g;
                }
            }
            return 1;
        }
    }
}
