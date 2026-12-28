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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

/** A datapack held in memory: the files of one snapshot under one namespace. */
public final class LandmarkPackResources extends AbstractPackResources {
    /** The namespace the files are under. */
    /** The names 1.21.1 reads. */
    private static final PackFoldersDto FOLDERS = new PackFoldersDto("loot_table", "structure");

    private final String namespace;

    /** The pack.mcmeta bytes. */
    private final byte[] metadata;

    /** The pack's data files by path. */
    private final Map<String, byte[]> files;

    /** The landmarks the pack was made from, when it was made from a snapshot. */
    private final Optional<LandmarkSnapshotEntity> snapshot;

    /** A pack holding these files in memory. */
    private LandmarkPackResources(
            PackLocationInfo location,
            String namespace,
            int packFormat,
            Map<String, byte[]> files,
            Optional<LandmarkSnapshotEntity> snapshot) {
        super(location);
        this.namespace = namespace;
        this.metadata =
                ("{\"pack\":{\"pack_format\":"
                                + packFormat
                                + ",\"description\":\"Steadings landmarks\"}}")
                        .getBytes(StandardCharsets.UTF_8);
        this.files = files;
        this.snapshot = snapshot;
    }

    /** Only the pack description, for the pack list: nothing is read from disk. */
    public static LandmarkPackResources metadataOnly(
            PackLocationInfo location, String namespace, int packFormat) {
        return new LandmarkPackResources(
                location, namespace, packFormat, Map.of(), Optional.empty());
    }

    /** The datapack made from one snapshot. */
    public static LandmarkPackResources of(
            PackLocationInfo location,
            String namespace,
            int packFormat,
            LandmarkSnapshotEntity snapshot) {
        return new LandmarkPackResources(
                location,
                namespace,
                packFormat,
                LandmarkDatapackMapper.files(namespace, snapshot, FOLDERS),
                Optional.of(snapshot));
    }

    /** The snapshot behind this pack, when it has one. */
    public Optional<LandmarkSnapshotEntity> snapshot() {
        return snapshot;
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... path) {
        return path.length == 1 && path[0].equals(PACK_META) ? supplier(metadata) : null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.SERVER_DATA || !location.getNamespace().equals(namespace)) return null;
        byte[] file = files.get(location.getPath());
        return file == null ? null : supplier(file);
    }

    @Override
    public void listResources(PackType type, String listed, String folder, ResourceOutput output) {
        if (type != PackType.SERVER_DATA || !listed.equals(namespace)) return;
        String prefix = folder + "/";
        files.forEach((path, file) -> {
            if (path.startsWith(prefix))
                output.accept(
                        ResourceLocation.fromNamespaceAndPath(namespace, path), supplier(file));
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.SERVER_DATA && !files.isEmpty() ? Set.of(namespace) : Set.of();
    }

    @Override
    public void close() {}

    /** Serves bytes as a pack file. */
    private static IoSupplier<InputStream> supplier(byte[] bytes) {
        return () -> new ByteArrayInputStream(bytes);
    }
}
