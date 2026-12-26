package com.steadings.features.anchor.game.payloads;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import com.steadings.features.anchor.data.formatters.AnchorSettingsFormatter;
import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Tells a client of the real anchors of one chunk that it has to know of, since it moves its own
 * player and lights its own world. It replaces what the client knew of that chunk, so an empty one
 * says there is none.
 */
public record RealSpotsPayload(
        ResourceKey<Level> dimension, long chunk, Map<Long, AnchorSettingsEntity> spots)
        implements CustomPacketPayload {
    public RealSpotsPayload {
        spots = Map.copyOf(spots);
    }

    /** The id of the network message. */
    public static final Type<RealSpotsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "real_anchors"));

    /** The settings travel as the text the landmark keeps them in. */
    public static final StreamCodec<RegistryFriendlyByteBuf, RealSpotsPayload> CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        buffer.writeResourceKey(payload.dimension);
                        buffer.writeLong(payload.chunk);
                        buffer.writeMap(
                                payload.spots,
                                (out, pos) -> out.writeLong(pos),
                                (out, settings) ->
                                        out.writeUtf(AnchorSettingsFormatter.json(settings)));
                    },
                    buffer ->
                            new RealSpotsPayload(
                                    buffer.readResourceKey(Registries.DIMENSION),
                                    buffer.readLong(),
                                    buffer.readMap(
                                            HashMap::new,
                                            in -> in.readLong(),
                                            in ->
                                                    AnchorSettingsParser.saved(
                                                            in.readUtf(), LOG::warn))));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
