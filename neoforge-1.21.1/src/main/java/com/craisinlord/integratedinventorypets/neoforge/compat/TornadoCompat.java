package com.craisinlord.integratedinventorypets.neoforge.compat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import weather2.ServerTickHandler;
import weather2.weathersystem.WeatherManagerServer;
import weather2.weathersystem.storm.StormObject;
import weather2.weathersystem.storm.WeatherObject;

public final class TornadoCompat {
    private TornadoCompat() {
    }

    public static long summon(ServerLevel level, ServerPlayer owner, Vec3 at) {
        WeatherManagerServer manager = ServerTickHandler.getWeatherManagerFor(level);
        StormObject storm = new StormObject(manager);
        storm.setupStorm(owner);
        storm.levelCurIntensityStage = StormObject.STATE_STAGE1;
        storm.levelStormIntensityMax = StormObject.STATE_STAGE1;
        storm.initPositions(new Vec3(at.x, StormObject.layers.get(storm.layer), at.z));
        manager.addStormObject(storm);
        manager.syncStormNew(storm);
        return storm.ID;
    }

    public static boolean exists(ServerLevel level, long id) {
        WeatherObject storm = ServerTickHandler.getWeatherManagerFor(level).lookupStormObjectsByID.get(id);
        return storm != null && !storm.isDead;
    }

    public static void remove(ServerLevel level, long id) {
        WeatherManagerServer manager = ServerTickHandler.getWeatherManagerFor(level);
        WeatherObject storm = manager.lookupStormObjectsByID.get(id);
        if (storm != null) {
            storm.remove();
            manager.removeWeatherObjectAndSync(storm);
        }
    }

    public static int clearAround(ServerLevel level, Vec3 center, double range) {
        WeatherManagerServer manager = ServerTickHandler.getWeatherManagerFor(level);
        List<WeatherObject> near = new ArrayList<>();
        for (WeatherObject storm : manager.getStormObjects()) {
            double dx = storm.pos.x - center.x;
            double dz = storm.pos.z - center.z;
            if (dx * dx + dz * dz <= range * range) {
                near.add(storm);
            }
        }
        for (WeatherObject storm : near) {
            storm.remove();
            manager.removeWeatherObjectAndSync(storm);
        }
        return near.size();
    }

    public static long id(Object storm) {
        return ((WeatherObject) storm).ID;
    }

    public static ServerLevel level(Object storm) {
        return ((WeatherObject) storm).manager.getWorld() instanceof ServerLevel level ? level : null;
    }

    public static void moveTo(Object storm, Vec3 pos) {
        StormObject object = (StormObject) storm;
        object.motion = new Vec3(pos.x - object.pos.x, 0.0, pos.z - object.pos.z);
        object.pos = pos;
        object.currentTopYBlock = object.calculateTopYBlock();
        object.posGround = new Vec3(pos.x, object.currentTopYBlock, pos.z);
    }

    public static Vec3 pos(Object storm) {
        return ((WeatherObject) storm).pos;
    }
}
