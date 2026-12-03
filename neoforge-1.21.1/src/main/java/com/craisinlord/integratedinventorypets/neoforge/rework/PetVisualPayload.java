package com.craisinlord.integratedinventorypets.neoforge.rework;

import com.craisinlord.integratedinventorypets.IntegratedInventoryPets;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PetVisualPayload(int entityId, int blazeCharges, boolean charged) implements CustomPacketPayload {
    public static final Type<PetVisualPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(IntegratedInventoryPets.MODID, "pet_visuals"));
    public static final StreamCodec<ByteBuf, PetVisualPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PetVisualPayload::entityId,
            ByteBufCodecs.VAR_INT, PetVisualPayload::blazeCharges,
            ByteBufCodecs.BOOL, PetVisualPayload::charged,
            PetVisualPayload::new);

    private static final Map<Integer, PetVisualPayload> SEEN = new ConcurrentHashMap<>();

    @Override
    public Type<PetVisualPayload> type() {
        return TYPE;
    }

    public static void remember(PetVisualPayload payload) {
        if (payload.blazeCharges < 0 && !payload.charged) {
            SEEN.remove(payload.entityId);
        } else {
            SEEN.put(payload.entityId, payload);
        }
    }

    public static int blazeCharges(int entityId) {
        PetVisualPayload payload = SEEN.get(entityId);
        return payload == null ? 0 : Math.max(0, payload.blazeCharges);
    }

    public static boolean charged(int entityId) {
        PetVisualPayload payload = SEEN.get(entityId);
        return payload != null && payload.charged;
    }

    public static void forgetAll() {
        SEEN.clear();
    }
}
