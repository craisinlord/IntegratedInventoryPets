package com.craisinlord.integratedinventorypets.neoforge.pet;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TremorzillaBeamPayload(int entityId, int ticks) implements CustomPacketPayload {
    public static final Type<TremorzillaBeamPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(IntegratedInventoryPets.MODID, "tremorzilla_beam"));
    public static final StreamCodec<ByteBuf, TremorzillaBeamPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, TremorzillaBeamPayload::entityId,
        ByteBufCodecs.VAR_INT, TremorzillaBeamPayload::ticks,
        TremorzillaBeamPayload::new);

    private static final float RAMP = 5.0F;
    private static final Map<Integer, long[]> BEAMS = new ConcurrentHashMap<>();

    @Override
    public Type<TremorzillaBeamPayload> type() {
        return TYPE;
    }

    public static void remember(TremorzillaBeamPayload payload, long gameTime) {
        if (payload.ticks <= 0) {
            BEAMS.remove(payload.entityId);
        } else {
            BEAMS.put(payload.entityId, new long[]{gameTime, payload.ticks});
        }
    }

    public static Set<Integer> active() {
        return BEAMS.keySet();
    }

    public static float progress(int entityId, long gameTime, float partialTick) {
        long[] beam = BEAMS.get(entityId);
        if (beam == null) {
            return 0.0F;
        }
        float age = gameTime - beam[0] + partialTick;
        if (age < 0.0F || age > beam[1] + 1) {
            BEAMS.remove(entityId);
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, Math.min(age / RAMP, (beam[1] - age) / RAMP)));
    }

    public static void forgetAll() {
        BEAMS.clear();
    }
}
