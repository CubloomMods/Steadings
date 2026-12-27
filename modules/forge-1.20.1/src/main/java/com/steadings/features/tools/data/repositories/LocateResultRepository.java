package com.steadings.features.tools.data.repositories;

import static com.steadings.core.constants.Constants.Locate.DIMENSION_KEY;
import static com.steadings.core.constants.Constants.Locate.FOUND_KEY;
import static com.steadings.core.constants.Constants.Locate.LANDMARK_KEY;
import static com.steadings.core.constants.Constants.Locate.PENDING_KEY;
import static com.steadings.core.constants.Constants.Locate.STORAGE_PATH;
import static com.steadings.core.constants.Constants.Locate.X_KEY;
import static com.steadings.core.constants.Constants.Locate.Z_KEY;
import static com.steadings.core.constants.Constants.Mod.MOD_ID;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/**
 * What searches found, in the command storage {@code steadings:locate}, which is saved with the
 * world. A player's result is under their UUID; a run without a player writes the top level.
 */
public final class LocateResultRepository {
    /** The command storage's id. */
    private static final ResourceLocation STORAGE =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, STORAGE_PATH);

    /** The keys a run without a player writes at the top level. */
    private static final List<String> RESULT_KEYS =
            List.of(FOUND_KEY, LANDMARK_KEY, DIMENSION_KEY, X_KEY, Z_KEY);

    /** Marks a player's search as running, with no earlier position. */
    public void pending(MinecraftServer server, UUID player) {
        CompoundTag entry = new CompoundTag();
        entry.putBoolean(PENDING_KEY, true);
        store(server, Optional.of(player), entry);
    }

    /** Records that a search has no position. */
    public void notFound(MinecraftServer server, Optional<UUID> player) {
        CompoundTag entry = new CompoundTag();
        entry.putBoolean(FOUND_KEY, false);
        store(server, player, entry);
    }

    /** Records where a landmark is; there is no height, as locating gives none. */
    public void found(
            MinecraftServer server,
            Optional<UUID> player,
            ResourceLocation landmark,
            ResourceKey<Level> dimension,
            BlockPos place) {
        CompoundTag entry = new CompoundTag();
        entry.putBoolean(FOUND_KEY, true);
        entry.putString(LANDMARK_KEY, landmark.toString());
        entry.putString(DIMENSION_KEY, dimension.location().toString());
        entry.putInt(X_KEY, place.getX());
        entry.putInt(Z_KEY, place.getZ());
        store(server, player, entry);
    }

    /** Replaces one result and leaves the others. */
    private static void store(MinecraftServer server, Optional<UUID> player, CompoundTag entry) {
        CompoundTag all = server.getCommandStorage().get(STORAGE).copy();
        if (player.isPresent()) {
            all.put(player.get().toString(), entry);
        } else {
            RESULT_KEYS.forEach(all::remove);
            all.merge(entry);
        }
        server.getCommandStorage().set(STORAGE, all);
    }
}
