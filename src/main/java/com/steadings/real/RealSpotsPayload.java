package com.steadings.real;

import com.steadings.Steadings;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

/** Tells a client of the real anchors of its dimension that it has to know of, since it moves its own player and lights its own world. */
public record RealSpotsPayload(ResourceKey<Level> dimension, Map<Long, RealSpot> spots) implements CustomPacketPayload {
    private static final int NO_LIGHT = -1;
    public static final Type<RealSpotsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Steadings.MOD_ID, "real_anchors"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RealSpotsPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeResourceKey(payload.dimension);
                buffer.writeMap(payload.spots, (out, pos) -> out.writeLong(pos), (out, spot) -> {
                    out.writeBoolean(spot.quicksand());
                    out.writeByte(spot.light().orElse(NO_LIGHT));
                    out.writeOptional(spot.flammable(), (to, flammable) -> to.writeBoolean(flammable));
                });
            },
            buffer -> new RealSpotsPayload(buffer.readResourceKey(Registries.DIMENSION),
                    buffer.readMap(HashMap::new, in -> in.readLong(), in -> {
                        boolean quicksand = in.readBoolean();
                        int light = in.readByte();
                        return new RealSpot(quicksand, light == NO_LIGHT ? OptionalInt.empty() : OptionalInt.of(light),
                                in.readOptional(from -> from.readBoolean()));
                    })));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
