package com.steadings.api;

import com.steadings.api.PublicEnums.LandmarkStatus;
import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.shared.game.mappers.PointMapper;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * The public way to find landmarks. Call on the server thread. No method generates or loads a
 * chunk, so only landmarks whose start chunk has been loaded at least once are known. To search
 * unexplored land, use Minecraft's own structure search and then ask for the status.
 */
public final class Landmarks {
    /** No instances: only static members. */
    private Landmarks() {}

    /**
     * The closest active landmark of a type in this dimension, at most maxDistance blocks away over
     * the ground.
     */
    public static Optional<LandmarkInfo> findNearest(
            ServerLevel level, ResourceLocation type, BlockPos origin, int maxDistance) {
        if (maxDistance < 0) return Optional.empty();
        return SavedLandmarkRepository.of(level)
                .index()
                .nearest(type.toString(), origin.getX(), origin.getZ(), maxDistance)
                .map(record -> info(level, type, record));
    }

    /**
     * Whether a landmark still stands. {@code UNKNOWN} means nothing is known of it, not that it is
     * destroyed.
     */
    public static LandmarkStatus status(MinecraftServer server, LandmarkRef ref) {
        ServerLevel level = server.getLevel(ref.dimension());
        if (level == null) return LandmarkStatus.UNKNOWN;
        return SavedLandmarkRepository.of(level)
                .index()
                .get(ref.type().toString(), ref.start().toLong())
                .map(record ->
                        record.destroyed() ? LandmarkStatus.DESTROYED : LandmarkStatus.ACTIVE)
                .orElse(LandmarkStatus.UNKNOWN);
    }

    /** Turns one stored landmark into what other mods are told about it. */
    private static LandmarkInfo info(
            ServerLevel level, ResourceLocation type, LandmarkRecordEntity record) {
        return new LandmarkInfo(
                new LandmarkRef(level.dimension(), type, new ChunkPos(record.startChunk())),
                PointMapper.blockPos(record.position()));
    }
}
