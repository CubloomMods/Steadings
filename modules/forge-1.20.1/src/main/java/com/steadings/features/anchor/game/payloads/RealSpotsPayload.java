package com.steadings.features.anchor.game.payloads;

import static com.steadings.core.constants.Constants.Log.LOG;

import com.steadings.features.anchor.data.formatters.AnchorSettingsFormatter;
import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Tells a client of the real anchors of one chunk that it has to know of, since it moves its own
 * player and lights its own world. It replaces what the client knew of that chunk, so an empty one
 * says there is none.
 */
public record RealSpotsPayload(
        ResourceKey<Level> dimension, long chunk, Map<Long, AnchorSettingsEntity> spots) {
    /** Copies the spots, so that nothing changes them on the way. */
    public RealSpotsPayload {
        spots = Map.copyOf(spots);
    }

    /** Writes it for the client. */
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeResourceKey(dimension);
        buffer.writeLong(chunk);
        buffer.writeMap(
                spots,
                (out, pos) -> out.writeLong(pos),
                (out, settings) -> out.writeUtf(AnchorSettingsFormatter.json(settings)));
    }

    /** Reads what the server wrote. */
    public static RealSpotsPayload decode(FriendlyByteBuf buffer) {
        return new RealSpotsPayload(
                buffer.readResourceKey(Registries.DIMENSION),
                buffer.readLong(),
                buffer.readMap(
                        HashMap::new,
                        in -> in.readLong(),
                        in -> AnchorSettingsParser.saved(in.readUtf(), LOG::warn)));
    }
}
