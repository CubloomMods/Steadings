package com.steadings.quicksand;

import com.steadings.Steadings;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;

/** Tells a client where the quicksand anchors of its dimension are, since it works out its own player's movement. */
public record QuicksandPayload(ResourceKey<Level> dimension, Set<Long> positions) implements CustomPacketPayload {
    public static final Type<QuicksandPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Steadings.MOD_ID, "quicksand"));
    public static final StreamCodec<RegistryFriendlyByteBuf, QuicksandPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeResourceKey(payload.dimension);
                buffer.writeCollection(payload.positions, (out, pos) -> out.writeLong(pos));
            },
            buffer -> new QuicksandPayload(buffer.readResourceKey(Registries.DIMENSION),
                    buffer.readCollection(HashSet::new, in -> in.readLong())));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
