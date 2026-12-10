package com.craisinlord.integratedinventorypets.neoforge.dev;

import static com.craisinlord.integratedinventorypets.neoforge.dev.PetShowcase.*;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import com.craisinlord.integratedinventorypets.neoforge.registry.IntegratedInventoryPetsNeoforgeItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

final class Scenes {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String Z = "minecraft:zombie", H = "minecraft:husk", S = "minecraft:skeleton", P = "minecraft:pillager",
        V = "minecraft:vindicator", ST = "minecraft:stray";

    private Scenes() {
    }

    static List<Scene> build() {
        List<Scene> list = new ArrayList<>();
        list.add(wall());
        list.add(cards());
        list.add(appleCow());
        list.add(fairie());
        list.add(leafyStorm());
        list.add(leafyFaq());
        list.add(magnetPull());
        list.add(magnetPush());
        list.add(luckyBlock());
        list.add(monolith());
        list.add(tremorsaurusRoar());
        list.add(tremorsaurusStomp());
        list.add(tremorzilla());
        list.add(deepOne());
        list.add(mussel());
        list.add(raycat());
        list.add(darkness());
        list.add(vesper());
        list.add(caramelize());
        list.add(sugarRush());
        list.add(dimensionalDoor());
        list.add(rainbowAnt());
        return list;
    }

    private static Scene wall() {
        Scene s = new Scene("wall").setup(GameType.CREATIVE, 6000);
        s.srv(p -> {
            var server = p.server;
            p.connection.teleport(local(0, 0, -8).x, local(0, 0, -8).y, local(0, 0, -8).z, YAW_VIEW, 0.0F);
            command(server, fill(-8, 0, 10, 8, 0, 10, "stripped_dark_oak_log[axis=z]"));
            command(server, fill(-8, 1, 10, 8, 6, 10, "dark_oak_planks"));
            command(server, fill(-9, 0, 10, -9, 7, 10, "spruce_log"));
            command(server, fill(9, 0, 10, 9, 7, 10, "spruce_log"));
            command(server, fill(-10, 7, 10, 10, 7, 10, "spruce_log[axis=z]"));
            command(server, fill(-10, 6, 9, 10, 6, 9, "spruce_slab[type=top]"));
            command(server, fill(-9, 0, 9, 9, 0, 9, "air"));
            command(server, set(-9, 8, 10, "lantern"));
            command(server, set(9, 8, 10, "lantern"));
            for (int r = -8; r <= 8; r += 4) {
                command(server, set(r, 5, 9, "lantern[hanging=true]"));
            }
            for (int r : new int[]{-10, 10}) {
                command(server, set(r, 0, 9, "spruce_planks"));
                command(server, set(r, 1, 9, "lantern"));
            }
            for (int i = 0; i < PETS.length; i++) {
                int row = i / 8, col = i % 8;
                int r = -7 + col * 2;
                int u = row == 0 ? 4 : 2;
                var pos = block(r, u, 9);
                command(server, String.format(Locale.ROOT,
                    "summon glow_item_frame %.1f %.1f %.1f {Facing:5b,TileX:%d,TileY:%d,TileZ:%d,Fixed:1b,Invulnerable:1b,Item:{id:\"%s\",count:1}}",
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, pos.getX(), pos.getY(), pos.getZ(), petId(PETS[i])));
            }
        });
        s.run(() -> Minecraft.getInstance().options.fov().set(50));
        s.cam(0, 3.6, -4.5, 0, 3.6, 10).wait(80).shot("01_pet_wall");
        s.run(() -> Minecraft.getInstance().options.fov().set(60));
        s.cam(-6.5, 2.4, 4.0, -1.0, 3.2, 10).wait(10).shot("02_pet_wall_angled");
        s.cam(5.5, 3.6, 5.5, 2.0, 3.0, 10).wait(10).shot("02b_pet_wall_angled_right");
        return s;
    }

    private static final float YAW_VIEW = 90.0F;

    private static Scene cards() {
        Scene s = new Scene("cards").setup(GameType.CREATIVE, 4000);
        s.cam(0, 3.0, -2, 0, 4.0, 20).wait(20);
        for (String pet : PETS) {
            int[] scale = new int[1];
            s.run(() -> {
                Minecraft mc = Minecraft.getInstance();
                scale[0] = Card.bestScale(mc, pet(pet));
                mc.options.guiScale().set(scale[0]);
                mc.resizeDisplay();
                mc.setScreen(new Card(pet(pet)));
                LOGGER.info("Showcase card {} at gui scale {}", pet, scale[0]);
            }).wait(4).shot("tooltip_" + pet.substring(4));
        }
        s.run(() -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(null);
            mc.options.guiScale().set(3);
            mc.resizeDisplay();
        });
        return s;
    }

    private static Scene ring(Scene s, String[] types, double radius, double offset, boolean ai, double health) {
        for (int i = 0; i < types.length; i++) {
            double ang = Math.toRadians(offset + i * 360.0 / types.length);
            s.mob(types[i], Math.sin(ang) * radius, Math.cos(ang) * radius, ai, health);
        }
        return s;
    }

    private static Scene appleCow() {
        Scene s = new Scene("apple_cow").setup(GameType.CREATIVE, 4000, petId("pet_apple_cow"));
        ring(s, new String[]{Z, H, P, V, Z, S}, 4.5, 20, false, 200);
        s.cam(7.5, 5.0, -6.0, 0, 0.8, 0.5).wait(15).use(false).wait(25).shot("apple_cow_shower_a").wait(15).shot("apple_cow_shower_b")
            .cam(3.5, 1.6, -3.5, 0, 1.2, 1.0).wait(8).shot("apple_cow_shower_c");
        return s;
    }

    private static Scene fairie() {
        Scene s = new Scene("fairie").setup(GameType.CREATIVE, 4000, petId("pet_fairie"));
        s.mob(Z, -2.0, 6.5, false, 200).mob(H, 0.3, 7.5, false, 200).mob(P, 2.4, 6.5, false, 200).mob(V, -0.8, 9.5, false, 200);
        s.cam(-4.0, 2.2, -1.5, 0.3, 1.2, 6.0).wait(15);
        for (int volley = 0; volley < 3; volley++) {
            s.srv(p -> {
                for (LivingEntity e : tagged(p.serverLevel())) {
                    shootAt(p, e, 2.2);
                }
            }).wait(5);
        }
        s.shot("fairie_arrows_a").wait(3).shot("fairie_arrows_b").wait(8).shot("fairie_arrows_c");
        return s;
    }

    private static Scene leafyStorm() {
        Scene s = new Scene("leafy_storm").setup(GameType.CREATIVE, 4000, petId("pet_leafy"));
        s.mob(Z, -2.5, 8.0, false, 400).mob(H, 0.0, 9.0, false, 400).mob(S, 2.5, 8.0, false, 400).mob(P, -1.2, 11.0, false, 400).mob(V, 1.4, 11.5, false, 400);
        s.view(YAW_VIEW, 2.0F).cam(-3.5, 2.6, -3.0, 0.0, 1.4, 6.0).wait(10).use(false)
            .wait(8).shot("leafy_storm_a").wait(5).shot("leafy_storm_b").wait(6).shot("leafy_storm_c")
            .cam(0.9, 2.3, -3.2, 0.0, 1.3, 6.0).wait(3).shot("leafy_storm_d");
        return s;
    }

    private static Scene leafyFaq() {
        Scene s = new Scene("leafy_faq").setup(GameType.CREATIVE, 4000, petId("pet_leafy"));
        s.mob(Z, -3.0, 7.0, false, 400).mob(H, 0.0, 8.0, false, 400).mob(S, 3.0, 7.0, false, 400).mob(P, -5.5, 9.5, false, 400)
            .mob(V, 5.0, 9.5, false, 400).mob(Z, 1.5, 11.0, false, 400);
        s.view(YAW_VIEW, 0.0F).cam(-4.0, 3.2, -5.0, 0.0, 4.0, 8.0).hud(Hud.CHAT).wait(10).use(true)
            .wait(3).shot("leafy_faq_a").wait(2).shot("leafy_faq_b").wait(3).shot("leafy_faq_c").wait(10).shot("leafy_faq_d");
        return s;
    }

    private static Scene magnetPull() {
        Scene s = new Scene("magnet_pull").setup(GameType.CREATIVE, 4000, petId("pet_magnet"));
        s.mob(Z, -2.0, 9.0, true, 200).mob(Z, 1.5, 10.0, true, 200).mob(H, 0.0, 12.0, true, 200).mob(V, 3.0, 12.5, true, 200).mob(P, -3.2, 12.0, true, 200);
        s.cmd("effect give @e[tag=iips] slowness 3 9 true");
        s.view(YAW_VIEW, 3.0F).cam(-5.5, 2.4, 2.5, 0.0, 1.0, 7.0).wait(12).use(false)
            .wait(2).shot("magnet_pull_a").wait(2).shot("magnet_pull_b").wait(2).shot("magnet_pull_c").wait(3).shot("magnet_pull_d");
        return s;
    }

    private static Scene magnetPush() {
        Scene s = new Scene("magnet_push").setup(GameType.CREATIVE, 4000, petId("pet_magnet"));
        ring(s, new String[]{Z, H, V, P, Z, S, H}, 2.6, 10, true, 200);
        s.cmd("effect give @e[tag=iips] slowness 3 9 true");
        s.cam(6.5, 4.0, -5.0, 0, 1.0, 0.5).wait(12).use(true)
            .wait(2).shot("magnet_push_a").wait(2).shot("magnet_push_b").wait(3).shot("magnet_push_c").wait(4).shot("magnet_push_d");
        return s;
    }

    private static Scene luckyBlock() {
        Scene s = new Scene("lucky_block").setup(GameType.CREATIVE, 4000, petId("pet_lucky_block"));
        s.cam(4.5, 2.6, -2.0, 0, 1.0, 2.5).wait(10);
        for (int i = 0; i < 4; i++) {
            char c = (char) ('a' + i);
            s.srv(p -> {
                clearEntities(p.serverLevel());
                resetArena(p.server);
                p.connection.teleport(local(0, 0, 0).x, local(0, 0, 0).y, local(0, 0, 0).z, YAW_VIEW, 0.0F);
            }).wait(25).use(false).wait(3).shot("lucky_block_" + c + "1").wait(8).shot("lucky_block_" + c + "2").wait(15).shot("lucky_block_" + c + "3");
        }
        return s;
    }

    private static Scene monolith() {
        Scene s = new Scene("monolith").setup(GameType.CREATIVE, 4000, petId("pet_monolith"));
        s.mob(V, 0.0, 6.0, false, 200).mob(Z, -2.6, 7.0, false, 200).mob(P, 2.6, 7.0, false, 200);
        s.view(YAW_VIEW, 6.0F).cam(-4.2, 2.2, 0.5, 0.0, 1.1, 5.0).wait(12).shot("monolith_before").use(false)
            .wait(1).shot("monolith_banish_a").wait(2).shot("monolith_banish_b").wait(4).shot("monolith_banish_c");
        return s;
    }

    private static Scene tremorsaurusRoar() {
        Scene s = new Scene("tremorsaurus_roar").setup(GameType.CREATIVE, 4000, petId("pet_tremorsaurus"));
        ring(s, new String[]{Z, H, V, P, Z, S}, 4.0, 15, true, 200);
        s.cmd("effect give @e[tag=iips] slowness 2 9 true");
        s.cam(6.5, 4.2, -5.5, 0, 1.0, 0.5).wait(12).use(false)
            .wait(2).shot("tremorsaurus_roar_a").wait(5).shot("tremorsaurus_roar_b").wait(12).shot("tremorsaurus_roar_c")
            .cam(0.0, 1.8, 2.6, 0.0, 1.4, -1.0).wait(2).shot("tremorsaurus_roar_front");
        return s;
    }

    private static Scene tremorsaurusStomp() {
        Scene s = new Scene("tremorsaurus_stomp").setup(GameType.SURVIVAL, 4000, petId("pet_tremorsaurus"));
        ring(s, new String[]{Z, H, V, P, Z, S}, 3.0, 15, true, 200);
        s.cmd("effect give @e[tag=iips] slowness 3 9 true", "effect give @a resistance 60 4 true");
        s.cam(7.0, 4.0, -5.5, 0, 1.5, 0.5).wait(12)
            .run(() -> freeze = false)
            .srv(p -> p.connection.teleport(local(0, 12, 0).x, local(0, 12, 0).y, local(0, 12, 0).z, YAW_VIEW, 0.0F))
            .until(() -> Minecraft.getInstance().player.getY() > ay + 6, 40)
            .shot("tremorsaurus_stomp_air")
            .until(() -> Minecraft.getInstance().player.onGround(), 80)
            .shot("tremorsaurus_stomp_a").wait(2).shot("tremorsaurus_stomp_b").wait(3).shot("tremorsaurus_stomp_c").wait(5).shot("tremorsaurus_stomp_d");
        return s;
    }

    private static Scene tremorzilla() {
        Scene s = new Scene("tremorzilla").setup(GameType.CREATIVE, 4000, petId("pet_tremorzilla"));
        s.mob(Z, 0.2, 7.0, false, 400).mob(H, -0.4, 10.0, false, 400).mob(V, 0.5, 13.0, false, 400).mob(P, -2.8, 9.0, false, 400).mob(S, 2.8, 11.0, false, 400);
        s.view(YAW_VIEW, 4.0F).cam(-5.5, 2.6, 1.5, 0.0, 1.3, 7.5).wait(12).use(false)
            .wait(18).shot("tremorzilla_charge").wait(18).shot("tremorzilla_beam_a").wait(10).shot("tremorzilla_beam_b")
            .cam(1.6, 2.2, -3.0, 0.0, 1.4, 6.0).wait(4).shot("tremorzilla_beam_c").wait(12).shot("tremorzilla_beam_d");
        return s;
    }

    private static Scene deepOne() {
        Scene s = new Scene("deep_one").setup(GameType.SURVIVAL, 4000, petId("pet_deep_one"), "alexscaves:pearl");
        s.cmd(fill(-6, -3, 2, 6, -1, 10, "water"), fill(-6, -4, 2, 6, -4, 10, "sand"), "effect give @a resistance 60 4 true");
        s.mob("alexscaves:deep_one", -2.5, 4.5, true, 60).mob("alexscaves:deep_one_knight", 1.5, 5.0, true, 60)
            .mob("alexscaves:deep_one", 3.5, 7.0, true, 60).mob("alexscaves:deep_one_mage", -1.0, 8.0, true, 60);
        s.view(YAW_VIEW, 10.0F).cam(5.0, 2.8, -3.0, 0.0, 0.0, 4.5).wait(60).shot("deep_one_peaceful_a").use(false)
            .wait(2).shot("deep_one_trade_a").wait(4).shot("deep_one_trade_b")
            .hud(Hud.FULL).noCam().view(YAW_VIEW, 20.0F).wait(4).shot("deep_one_trade_fp").hud(Hud.NONE)
            .cam(-4.5, 2.4, -2.0, 0.0, 0.0, 5.0).wait(40).shot("deep_one_peaceful_b");
        return s;
    }

    private static Scene mussel() {
        Scene s = new Scene("mussel").setup(GameType.SURVIVAL, 4000, petId("pet_mussel"));
        s.cmd("effect give @a resistance 60 4 true");
        s.mob(S, -1.5, 9.0, true, 200).mob(S, 1.8, 10.0, true, 200).mob(ST, 0.0, 12.0, true, 200);
        s.view(YAW_VIEW, 0.0F).cam(-4.2, 1.9, 1.0, 0.0, 1.2, 2.0).wait(20);
        for (int i = 0; i < 12; i++) {
            double r = (i % 3 - 1) * 0.6;
            double u = 1.0 + (i % 2) * 0.4;
            s.srv(p -> arrowsAt(p, null, r, u + 0.6, 7.0, 1.6)).wait(2);
            if (i >= 6 && i % 2 == 0) {
                s.shot("mussel_bounce_" + (char) ('a' + (i - 6) / 2));
            }
        }
        s.wait(2).shot("mussel_bounce_d").wait(20).shot("mussel_bounce_e");
        return s;
    }

    private static Scene raycat() {
        Scene s = new Scene("raycat").setup(GameType.SURVIVAL, 4000, petId("pet_raycat"));
        ring(s, new String[]{Z, H, V, P, Z, S, H}, 4.5, 10, false, 600);
        s.srv(p -> {
            p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024.0);
            p.setHealth(1024.0F);
        }).wait(5);
        for (int i = 0; i < 6; i++) {
            s.srv(p -> {
                p.setHealth(1024.0F);
                p.invulnerableTime = 0;
                boolean hit = p.hurt(p.damageSources().generic(), 120.0F);
                LOGGER.info("Showcase raycat hit={} hp={} creative={} active={} charge={}", hit, p.getHealth(), p.isCreative(),
                    !IntegratedInventoryPetsNeoforgeItems.PET_RAYCAT.get().activePet(p).isEmpty(), customFloat(p.getInventory().getItem(0), "charge"));
            }).wait(12);
        }
        s.wait(10)
            .srv(p -> LOGGER.info("Showcase raycat charge {}", customFloat(p.getInventory().getItem(0), "charge")))
            .cam(7.0, 4.5, -6.0, 0, 1.0, 0.5).wait(10).use(false)
            .wait(1).shot("raycat_burst_a").wait(2).shot("raycat_burst_b").wait(4).shot("raycat_burst_c")
            .cam(3.0, 1.6, -3.0, 0, 1.2, 1.0).wait(2).shot("raycat_burst_d");
        return s;
    }

    private static Scene darkness() {
        Scene s = new Scene("darkness").setup(GameType.CREATIVE, 12800, petId("pet_darkness"));
        ring(s, new String[]{Z, H, V, P, Z, S}, 4.0, 15, false, 200);
        s.cam(6.0, 3.6, -5.5, 0, 1.0, 0.5).wait(12).shot("darkness_before").use(false)
            .wait(1).shot("darkness_lights_out_a").wait(3).shot("darkness_lights_out_b").wait(8).shot("darkness_lights_out_c")
            .noCam().wait(3).shot("darkness_lights_out_fp");
        return s;
    }

    private static Scene vesper() {
        Scene s = new Scene("vesper").setup(GameType.CREATIVE, 13000, petId("pet_vesper"));
        s.cmd(fill(-6, 0, 4, 6, 4, 4, "stone_bricks"), fill(-6, 0, 5, 6, 0, 5, "mossy_cobblestone"));
        s.mob(Z, -2.5, 7.0, false, 200).mob(S, 0.5, 8.5, false, 200).mob(P, 3.0, 7.5, false, 200).mob(V, -0.8, 11.0, false, 200)
            .mob(H, 4.5, 11.5, false, 200);
        s.view(YAW_VIEW, -8.0F).wait(12).use(false)
            .wait(3).shot("vesper_sonar_a").wait(10).shot("vesper_sonar_b")
            .cam(-5.0, 6.5, -4.0, 0.0, 1.5, 7.0).wait(3).shot("vesper_sonar_c");
        return s;
    }

    private static Scene caramelize() {
        Scene s = new Scene("caramelize").setup(GameType.CREATIVE, 4000, petId("pet_caramel_cube"));
        s.mob(V, 0.0, 5.0, false, 200).mob(Z, -2.5, 7.0, false, 200).mob(H, 2.5, 7.5, false, 200);
        s.view(YAW_VIEW, 8.0F).cam(-3.8, 2.0, 1.0, 0.0, 1.1, 4.5).wait(12).use(false)
            .wait(1).shot("caramelize_a").wait(3).shot("caramelize_b").wait(6).shot("caramelize_c");
        return s;
    }

    private static Scene sugarRush() {
        Scene s = new Scene("sugar_rush").setup(GameType.CREATIVE, 4000, petId("pet_caramel_cube"));
        s.cam(3.0, 2.0, 3.0, 0.0, 1.0, 0.0).wait(10).use(true)
            .wait(6).shot("sugar_rush_a").hud(Hud.EFFECTS).noCam().wait(4).shot("sugar_rush_fp").hud(Hud.NONE);
        return s;
    }

    private static Scene dimensionalDoor() {
        Scene s = new Scene("dimensional_door").setup(GameType.CREATIVE, 4000, petId("pet_dimensional_door"));
        s.cam(3.0, 2.0, 3.0, 0.0, 1.0, 0.0).wait(10).use(false).wait(2).shot("dimensional_door_leave")
            .noCam().run(() -> hold = false)
            .until(() -> Minecraft.getInstance().level.dimension().location().getNamespace().equals("dimdoors"), 400)
            .wait(60).run(() -> {
                Minecraft mc = Minecraft.getInstance();
                LOGGER.info("Showcase pocket at {} in {} yaw {}", mc.player.position(), mc.level.dimension().location(), mc.player.getYRot());
                holdYaw = mc.player.getYRot();
                hold = true;
            });
        for (int i = 0; i < 4; i++) {
            int k = i;
            s.run(() -> {
                holdYaw = holdYaw + (k == 0 ? 0 : 90);
                holdPitch = 5.0F;
            }).wait(5).shot("dimensional_door_pocket_fp_" + k);
        }
        s.camRel(-1.5, 1.4, 1.2, 4.0).wait(4).shot("dimensional_door_pocket_tp_a")
            .camRel(3.0, 1.4, 1.5, 1.0).wait(4).shot("dimensional_door_pocket_tp_b")
            .noCam().use(false).run(() -> hold = false)
            .until(() -> Minecraft.getInstance().level.dimension().location().getPath().equals("overworld"), 200)
            .wait(20).run(() -> hold = true);
        return s;
    }

    private static Scene rainbowAnt() {
        Scene s = new Scene("rainbow_ant").setup(GameType.CREATIVE, 4000, petId("pet_rainbow_ant"));
        s.srv(PetShowcase::feedSugar).wait(10)
            .cam(3.0, 2.0, 3.0, 0.0, 1.0, 0.0).wait(5).use(false)
            .wait(4).shot("rainbow_ant_warp_a").noCam().hud(Hud.FULL).wait(10).shot("rainbow_ant_warp_b").wait(20).shot("rainbow_ant_warp_c")
            .hud(Hud.NONE).run(() -> hold = false)
            .until(() -> Minecraft.getInstance().level.dimension().location().getNamespace().equals("infinity"), 2400)
            .wait(120).run(() -> {
                Minecraft mc = Minecraft.getInstance();
                LOGGER.info("Showcase infinity at {} in {} effects {}", mc.player.position(), mc.level.dimension().location(), mc.player.getActiveEffects());
                holdYaw = mc.player.getYRot();
                holdPitch = 10.0F;
                hold = true;
            });
        for (int i = 0; i < 4; i++) {
            int k = i;
            s.run(() -> holdYaw = holdYaw + (k == 0 ? 0 : 90)).wait(6).hud(Hud.EFFECTS).shot("rainbow_ant_world_fp_" + k).hud(Hud.NONE).wait(2)
                .shot("rainbow_ant_world_clean_" + k);
        }
        s.hud(Hud.FULL).wait(3).shot("rainbow_ant_world_hud").hud(Hud.NONE)
            .camRel(4.0, 2.0, 1.5, 2.0).wait(4).shot("rainbow_ant_world_tp_a")
            .camRel(-4.0, 1.0, 2.0, 0.0).wait(4).shot("rainbow_ant_world_tp_b")
            .noCam().use(false).run(() -> hold = false)
            .until(() -> Minecraft.getInstance().level.dimension().location().getPath().equals("overworld"), 400)
            .wait(20).run(() -> hold = true);
        return s;
    }
}
