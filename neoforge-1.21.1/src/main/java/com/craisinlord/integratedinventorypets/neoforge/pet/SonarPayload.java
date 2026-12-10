package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SonarPayload(int[] entityIds, int ticks) implements CustomPacketPayload {
    public static final Type<SonarPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(IntegratedInventoryPets.MODID, "vesper_sonar"));
    public static final StreamCodec<ByteBuf, SonarPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).map(list -> list.stream().mapToInt(Integer::intValue).toArray(),
            array -> java.util.Arrays.stream(array).boxed().toList()), SonarPayload::entityIds,
        ByteBufCodecs.VAR_INT, SonarPayload::ticks,
        SonarPayload::new);

    private static final Map<Integer, Long> GLOWING = new ConcurrentHashMap<>();

    @Override
    public Type<SonarPayload> type() {
        return TYPE;
    }

    public static void remember(SonarPayload payload) {
        long until = System.currentTimeMillis() + payload.ticks * 50L;
        for (int id : payload.entityIds) {
            GLOWING.put(id, until);
        }
    }

    public static boolean glowing(int entityId) {
        Long until = GLOWING.get(entityId);
        if (until == null) {
            return false;
        }
        if (until < System.currentTimeMillis()) {
            GLOWING.remove(entityId);
            return false;
        }
        return true;
    }

    public static void forgetAll() {
        GLOWING.clear();
    }
}
