package com.steadings.features.landmark.data.repositories;

import static com.steadings.core.constants.Constants.Instance.SAVED_DATA_NAME;
import static com.steadings.core.constants.Constants.Log.LOG;

import com.steadings.core.constants.Enums.GrudgeStance;
import com.steadings.features.anchor.data.formatters.AnchorSettingsFormatter;
import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.landmark.domain.entities.GuardedAreaEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.landmark.domain.repositories.LandmarkRepository;
import com.steadings.features.landmark.domain.states.LandmarkIndexState;
import com.steadings.features.reaction.data.parsers.ReactionParser;
import com.steadings.features.reaction.domain.entities.LandmarkMemoryEntity;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.features.reaction.domain.entities.ReinforcementEntity;
import com.steadings.features.reaction.domain.entities.RuleMarkEntity;
import com.steadings.features.resident.data.mappers.ResidentMapper;
import com.steadings.features.resident.domain.entities.GrudgeEntity;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.shared.domain.entities.PointEntity;
import com.steadings.shared.game.mappers.PointMapper;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;

/** The landmark state of one dimension, saved with the world. */
public final class SavedLandmarkRepository extends SavedData implements LandmarkRepository {
    /** The dimension this state belongs to, set by {@link #of}. */
    private ServerLevel level;

    /** The landmarks held. */
    private final LandmarkIndexState index = new LandmarkIndexState();

    /**
     * Saved entries that could not be read, kept as they were so that saving does not lose them.
     */
    private final List<CompoundTag> unreadable = new ArrayList<>();

    /** The landmark state of a dimension, created empty when it has none. Server thread only. */
    public static SavedLandmarkRepository of(ServerLevel level) {
        SavedLandmarkRepository found =
                level.getDataStorage()
                        .computeIfAbsent(
                                SavedLandmarkRepository::load,
                                SavedLandmarkRepository::new,
                                SAVED_DATA_NAME);
        found.level = level;
        return found;
    }

    /**
     * Whether the save holds an entry for a landmark that could not be read. Such a landmark is not
     * in the index, and must not be recorded again as a new one.
     */
    public boolean holdsUnreadable(String type, long startChunk) {
        return unreadable.stream()
                .anyMatch(entry ->
                        entry.getString("type").equals(type)
                                && entry.getLong("start") == startChunk);
    }

    @Override
    public LandmarkIndexState index() {
        return index;
    }

    /**
     * Destroys whatever is anchored at a block that no longer holds its anchor.
     *
     * @return the landmarks destroyed just now
     */
    public List<LandmarkRecordEntity> anchorLost(BlockPos pos) {
        List<LandmarkRecordEntity> lost = index.destroyAt(PointMapper.point(pos));
        for (LandmarkRecordEntity record : lost) {
            LOG.info("Landmark '{}' at {} was destroyed", record.type(), pos.toShortString());
            setDirty();
        }
        return lost;
    }

    /**
     * Whether a standing landmark's anchor here is looked after tick by tick, rather than by the
     * anchor block.
     */
    public boolean watches(BlockPos pos) {
        PointEntity block = PointMapper.point(pos);
        return index.anchoredIn(block.chunk()).stream()
                .anyMatch(record ->
                        record.real().isPresent() && record.anchor().orElseThrow().equals(block));
    }

    /**
     * Writes this dimension's landmark state to its own file now, and nothing else the dimension
     * has to save.
     *
     * @return whether it reached the disk; on failure it stays dirty and the cause is logged
     */
    @Override
    public boolean commit() {
        File file =
                DimensionType.getStorageFolder(
                                level.dimension(),
                                level.getServer().getWorldPath(LevelResource.ROOT))
                        .resolve("data")
                        .resolve(SAVED_DATA_NAME + ".dat")
                        .toFile();
        try {
            // A save still being written in the background must not overwrite this one.
            CompoundTag root = new CompoundTag();
            root.put("data", save(new CompoundTag()));
            NbtUtils.addCurrentDataVersion(root);
            // Written beside it first, so that a crash leaves the old file whole.
            Files.createDirectories(file.toPath().getParent());
            File written = new File(file.getPath() + ".tmp");
            NbtIo.writeCompressed(root, written);
            Files.move(written.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE);
            setDirty(false);
            return true;
        } catch (IOException | RuntimeException failed) {
            setDirty();
            LOG.error("Could not save {}", file, failed);
            return false;
        }
    }

    /** A point as the three numbers it is saved as. */
    private static int[] array(PointEntity point) {
        return new int[] {point.x(), point.y(), point.z()};
    }

    /** A point read back from its saved numbers. */
    private static PointEntity point(int[] array) {
        return new PointEntity(array[0], array[1], array[2]);
    }

    /** One resident slot as it is saved. */
    private static CompoundTag save(ResidentSlotEntity slot) {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", slot.name());
        tag.putIntArray("marker", array(slot.position()));
        tag.putInt("rotation", slot.rotation());
        tag.put(
                "resident",
                ResidentMapper.CODEC
                        .encodeStart(NbtOps.INSTANCE, slot.resident())
                        .getOrThrow(false, LOG::error));
        slot.occupant().ifPresent(occupant -> tag.putUUID("occupant", occupant));
        tag.putBoolean("alive", slot.alive());
        tag.putLong("due", slot.due());
        if (slot.departed()) tag.putBoolean("departed", true);
        if (!slot.grudges().isEmpty()) {
            ListTag grudges = new ListTag();
            slot.grudges()
                    .forEach(grudge -> {
                        CompoundTag entry = new CompoundTag();
                        entry.putUUID("player", grudge.player());
                        entry.putString("stance", grudge.stance().name());
                        entry.putLong("until", grudge.until());
                        entry.putBoolean("ignoreHome", grudge.ignoreHome());
                        grudges.add(entry);
                    });
            tag.put("grudges", grudges);
        }
        return tag;
    }

    /** Reads one saved resident slot. */
    private static ResidentSlotEntity slot(CompoundTag tag) {
        ResidentEntity resident =
                ResidentMapper.CODEC
                        .parse(NbtOps.INSTANCE, tag.getCompound("resident"))
                        .getOrThrow(false, LOG::error);
        ResidentSlotEntity slot =
                new ResidentSlotEntity(
                        tag.getString("name"),
                        point(tag.getIntArray("marker")),
                        tag.getInt("rotation"),
                        resident,
                        tag.hasUUID("occupant")
                                ? Optional.of(tag.getUUID("occupant"))
                                : Optional.empty(),
                        tag.getBoolean("alive"),
                        tag.getLong("due"));
        tag.getList("grudges", Tag.TAG_COMPOUND)
                .forEach(element -> {
                    CompoundTag grudge = (CompoundTag) element;
                    slot.hold(
                            new GrudgeEntity(
                                    grudge.getUUID("player"),
                                    GrudgeStance.valueOf(grudge.getString("stance")),
                                    grudge.getLong("until"),
                                    grudge.getBoolean("ignoreHome")));
                });
        if (tag.getBoolean("departed")) slot.depart();
        return slot;
    }

    /**
     * A landmark whose saved reactions this version cannot read goes on without them; the world
     * still loads. Their text and what the landmark remembers stay in the save.
     */
    public static ReactionsEntity reactions(String type, String source) {
        try {
            return ReactionParser.stored(source);
        } catch (IllegalArgumentException unreadable) {
            LOG.error(
                    "Landmark '{}' has reactions that cannot be read, so it has none: {}",
                    type,
                    unreadable.getMessage());
            return ReactionsEntity.unreadable(source);
        }
    }

    /** Writes a landmark's reaction memory into its saved entry. */
    private static void save(LandmarkMemoryEntity memory, CompoundTag entry) {
        ListTag standings = new ListTag();
        memory.standings()
                .forEach((player, value) -> {
                    CompoundTag standing = new CompoundTag();
                    standing.putUUID("player", player);
                    standing.putInt("value", value);
                    standings.add(standing);
                });
        entry.put("standings", standings);
        ListTag used = new ListTag();
        memory.used().forEach(mark -> used.add(save(mark)));
        entry.put("used", used);
        ListTag cooling = new ListTag();
        memory.coolingDown()
                .forEach((mark, until) -> {
                    CompoundTag tag = save(mark);
                    tag.putLong("until", until);
                    cooling.add(tag);
                });
        entry.put("cooling", cooling);
        ListTag brought = new ListTag();
        memory.reinforcements()
                .forEach(one -> {
                    CompoundTag tag = new CompoundTag();
                    tag.putUUID("id", one.id());
                    tag.putString("group", one.group());
                    tag.putString("dimension", one.dimension());
                    tag.putLong("chunk", one.chunk());
                    one.target().ifPresent(player -> tag.putUUID("target", player));
                    brought.add(tag);
                });
        entry.put("reinforcements", brought);
    }

    /** One once-only or cooldown mark as it is saved. */
    private static CompoundTag save(RuleMarkEntity mark) {
        CompoundTag tag = new CompoundTag();
        tag.putString("rule", mark.rule());
        mark.player().ifPresent(player -> tag.putUUID("player", player));
        return tag;
    }

    /** Reads a once-only or cooldown mark, with its player when it has one. */
    private static RuleMarkEntity mark(CompoundTag tag) {
        Optional<UUID> player =
                tag.hasUUID("player") ? Optional.of(tag.getUUID("player")) : Optional.empty();
        return new RuleMarkEntity(tag.getString("rule"), player);
    }

    /** Restores a landmark's memory from its saved form. */
    private static void load(CompoundTag entry, LandmarkMemoryEntity memory) {
        entry.getList("standings", Tag.TAG_COMPOUND)
                .forEach(element -> {
                    CompoundTag standing = (CompoundTag) element;
                    memory.setStanding(standing.getUUID("player"), standing.getInt("value"));
                });
        entry.getList("used", Tag.TAG_COMPOUND)
                .forEach(element -> memory.use(mark((CompoundTag) element)));
        entry.getList("cooling", Tag.TAG_COMPOUND)
                .forEach(element -> {
                    CompoundTag tag = (CompoundTag) element;
                    memory.cool(mark(tag), tag.getLong("until"));
                });
        entry.getList("reinforcements", Tag.TAG_COMPOUND)
                .forEach(element -> {
                    CompoundTag tag = (CompoundTag) element;
                    Optional<UUID> target =
                            tag.hasUUID("target")
                                    ? Optional.of(tag.getUUID("target"))
                                    : Optional.empty();
                    memory.count(
                            new ReinforcementEntity(
                                    tag.getUUID("id"),
                                    tag.getString("group"),
                                    tag.getString("dimension"),
                                    tag.getLong("chunk"),
                                    target));
                });
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag landmarks = new ListTag();
        for (LandmarkRecordEntity record : index.all()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("type", record.type());
            record.template().ifPresent(id -> entry.putString("template", id));
            entry.putLong("start", record.startChunk());
            entry.putIntArray("pos", array(record.position()));
            record.anchor().ifPresent(anchor -> entry.putIntArray("anchor", array(anchor)));
            entry.putBoolean("destroyed", record.destroyed());
            record.guarded()
                    .ifPresent(area -> {
                        entry.putIntArray("guardedMin", array(area.min()));
                        entry.putIntArray("guardedMax", array(area.max()));
                    });
            record.real()
                    .ifPresent(real -> {
                        CompoundTag tag2 = new CompoundTag();
                        tag2.putString("settings", AnchorSettingsFormatter.json(real.settings()));
                        tag2.putString("block", real.block());
                        real.unplaced().ifPresent(state -> tag2.putString("unplaced", state));
                        real.falling().ifPresent(entity -> tag2.putUUID("falling", entity));
                        real.fallingAt().ifPresent(at -> tag2.putIntArray("fallingAt", array(at)));
                        entry.put("real", tag2);
                    });
            ListTag slots = new ListTag();
            record.slots().forEach(slot -> slots.add(save(slot)));
            entry.put("slots", slots);
            if (!record.reactions().source().isEmpty()) {
                entry.putString("reactions", record.reactions().source());
                save(record.memory(), entry);
            }
            landmarks.add(entry);
        }
        unreadable.forEach(entry -> landmarks.add(entry.copy()));
        tag.put("landmarks", landmarks);
        return tag;
    }

    /** Reads the saved landmarks of a dimension. */
    private static SavedLandmarkRepository load(CompoundTag tag) {
        SavedLandmarkRepository data = new SavedLandmarkRepository();
        for (Tag element : tag.getList("landmarks", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            try {
                data.index.register(record(entry));
            } catch (RuntimeException broken) {
                // One bad entry must not take the other landmarks' state with it.
                LOG.error(
                        "A saved landmark of type '{}' cannot be read. It is kept in the save as it is"
                                + " and ignored",
                        entry.getString("type"),
                        broken);
                data.unreadable.add(entry);
            }
        }
        return data;
    }

    /** Reads one saved landmark, and fails when any part of it cannot be read. */
    private static LandmarkRecordEntity record(CompoundTag entry) {
        Optional<PointEntity> anchor =
                entry.contains("anchor")
                        ? Optional.of(point(entry.getIntArray("anchor")))
                        : Optional.empty();
        LandmarkRecordEntity record =
                new LandmarkRecordEntity(
                        entry.getString("type"),
                        entry.getLong("start"),
                        point(entry.getIntArray("pos")),
                        anchor,
                        entry.getBoolean("destroyed"),
                        entry.getList("slots", Tag.TAG_COMPOUND).stream()
                                .map(slot -> slot((CompoundTag) slot))
                                .toList(),
                        reactions(entry.getString("type"), entry.getString("reactions")));
        load(entry, record.memory());
        if (entry.contains("guardedMin"))
            record.guard(
                    new GuardedAreaEntity(
                            point(entry.getIntArray("guardedMin")),
                            point(entry.getIntArray("guardedMax"))));
        if (entry.contains("template")) record.builtFrom(entry.getString("template"));
        if (entry.contains("real", Tag.TAG_COMPOUND)) {
            CompoundTag real = entry.getCompound("real");
            RealAnchorEntity standing =
                    new RealAnchorEntity(
                            AnchorSettingsParser.saved(real.getString("settings"), LOG::warn),
                            real.getString("block"),
                            real.hasUUID("falling")
                                    ? Optional.of(real.getUUID("falling"))
                                    : Optional.empty(),
                            real.contains("fallingAt")
                                    ? Optional.of(point(real.getIntArray("fallingAt")))
                                    : Optional.empty());
            if (real.contains("unplaced")) standing.toPlace(real.getString("unplaced"));
            record.anchoredBy(standing);
        }
        return record;
    }
}
