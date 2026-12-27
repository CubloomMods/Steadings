package com.steadings.features.landmark.game.packsources;

import static com.steadings.core.constants.Constants.Log.LOG;

import com.steadings.features.landmark.domain.entities.LandmarkSnapshotEntity;
import com.steadings.features.landmark.game.packresources.LandmarkPackResources;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;

/**
 * Offers the configured landmarks as a required datapack. Each world load gets a new source, which
 * reads the configuration once and keeps it: world generation and residents agree, nothing is read
 * while generating, and /reload changes nothing.
 */
public final class LandmarkPackSource implements RepositorySource {
    /** The namespace of the generated files. */
    private final String namespace;

    /** The mod version the pack declares. */
    private final String version;

    /** Reads the config folder. */
    private final Supplier<LandmarkSnapshotEntity> loader;

    /** What was read, empty until the pack is first opened. */
    private Optional<LandmarkSnapshotEntity> snapshot = Optional.empty();

    /** Offers the landmarks that {@code loader} reads as a datapack. */
    public LandmarkPackSource(
            String namespace, String version, Supplier<LandmarkSnapshotEntity> loader) {
        this.namespace = namespace;
        this.version = version;
        this.loader = loader;
    }

    @Override
    public void loadPacks(Consumer<Pack> packs) {
        // The "known pack" identity is what mod datapacks carry; with it Minecraft treats the world
        // generation as stable.
        PackLocationInfo location =
                new PackLocationInfo(
                        namespace + ":landmarks",
                        Component.literal("Steadings landmarks"),
                        PackSource.BUILT_IN,
                        Optional.of(new KnownPack(namespace, "landmarks", version)));
        int format = SharedConstants.getCurrentVersion().getPackVersion(PackType.SERVER_DATA);
        Pack pack =
                Pack.readMetaAndCreate(
                        location,
                        new Pack.ResourcesSupplier() {
                            @Override
                            public PackResources openPrimary(PackLocationInfo info) {
                                return LandmarkPackResources.metadataOnly(info, namespace, format);
                            }

                            @Override
                            public PackResources openFull(
                                    PackLocationInfo info, Pack.Metadata metadata) {
                                return LandmarkPackResources.of(
                                        info, namespace, format, snapshot());
                            }
                        },
                        PackType.SERVER_DATA,
                        new PackSelectionConfig(true, Pack.Position.BOTTOM, false));
        if (pack != null) packs.accept(pack);
    }

    /** Loads the landmarks once for each world, and logs the problems. */
    private synchronized LandmarkSnapshotEntity snapshot() {
        if (snapshot.isEmpty()) {
            LandmarkSnapshotEntity read = loader.get();
            LOG.info("Loaded {} landmark(s)", read.landmarks().size());
            read.problems().forEach(problem -> LOG.warn("{}", problem));
            snapshot = Optional.of(read);
        }
        return snapshot.get();
    }
}
