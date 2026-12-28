package com.steadings.features.landmark.game.packresources;

import com.steadings.features.landmark.data.dtos.PackFoldersDto;
import com.steadings.features.landmark.data.mappers.LandmarkDatapackMapper;
import com.steadings.features.landmark.domain.entities.LandmarkSnapshotEntity;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

/** A datapack held in memory: the files of one snapshot under one namespace. */
public final class LandmarkPackResources extends AbstractPackResources {
    /** The names 1.20.1 reads. */
    private static final PackFoldersDto FOLDERS = new PackFoldersDto("loot_tables", "structures");

    private final String namespace;

    private final byte[] metadata;

    private final Supplier<LandmarkSnapshotEntity> loader;

    /** Null until something reads more than the pack's description. */
    private Map<String, byte[]> files;

    /**
     * A pack of the landmarks the loader reads, which it is asked for only when a file is needed.
     */
    public LandmarkPackResources(
            String id, String namespace, int packFormat, Supplier<LandmarkSnapshotEntity> loader) {
        super(id, true);
        this.namespace = namespace;
        this.metadata =
                ("{\"pack\":{\"pack_format\":"
                                + packFormat
                                + ",\"description\":\"Steadings landmarks\"}}")
                        .getBytes(StandardCharsets.UTF_8);
        this.loader = loader;
    }

    /** The landmarks this pack was made of. */
    public Optional<LandmarkSnapshotEntity> snapshot() {
        return Optional.of(loader.get());
    }

    /** The datapack's files by path. */
    private synchronized Map<String, byte[]> files() {
        if (files == null) files = LandmarkDatapackMapper.files(namespace, loader.get(), FOLDERS);
        return files;
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... path) {
        return path.length == 1 && path[0].equals(PACK_META) ? supplier(metadata) : null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.SERVER_DATA || !location.getNamespace().equals(namespace)) return null;
        byte[] file = files().get(location.getPath());
        return file == null ? null : supplier(file);
    }

    @Override
    public void listResources(PackType type, String listed, String folder, ResourceOutput output) {
        if (type != PackType.SERVER_DATA || !listed.equals(namespace)) return;
        String prefix = folder + "/";
        files().forEach((path, file) -> {
            if (path.startsWith(prefix))
                output.accept(
                        ResourceLocation.fromNamespaceAndPath(namespace, path), supplier(file));
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.SERVER_DATA && !files().isEmpty() ? Set.of(namespace) : Set.of();
    }

    @Override
    public void close() {}

    /** A file held in memory, as the game reads files. */
    private static IoSupplier<InputStream> supplier(byte[] bytes) {
        return () -> new ByteArrayInputStream(bytes);
    }
}
