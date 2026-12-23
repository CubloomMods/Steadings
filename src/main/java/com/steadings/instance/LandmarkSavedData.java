package com.steadings.instance;

import com.steadings.Steadings;
import com.steadings.resident.Resident;
import com.steadings.resident.ResidentSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Optional;

/** The only owner of a dimension's landmark state, saved with that dimension. Server thread only. */
public final class LandmarkSavedData extends SavedData {
    private static final String NAME = "steadings_landmarks";
    private static final Factory<LandmarkSavedData> FACTORY = new Factory<>(LandmarkSavedData::new, LandmarkSavedData::load);

    private final LandmarkIndex index = new LandmarkIndex();

    public static LandmarkSavedData of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public LandmarkIndex index() {
        return index;
    }

    /** Destroys whatever is anchored at a block that no longer holds its anchor. */
    public void anchorLost(BlockPos pos) {
        for (LandmarkRecord record : index.destroyAt(point(pos))) {
            Steadings.LOG.info("Landmark '{}' at {} was destroyed", record.type(), pos.toShortString());
            setDirty();
        }
    }

    public static Point point(BlockPos pos) {
        return new Point(pos.getX(), pos.getY(), pos.getZ());
    }

    public static BlockPos blockPos(Point point) {
        return new BlockPos(point.x(), point.y(), point.z());
    }

    private static int[] array(Point point) {
        return new int[] {point.x(), point.y(), point.z()};
    }

    private static Point point(int[] array) {
        return new Point(array[0], array[1], array[2]);
    }

    private static CompoundTag save(ResidentSlot slot) {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", slot.name());
        tag.putIntArray("marker", array(slot.marker()));
        tag.putInt("rotation", slot.rotation());
        tag.putString("entity", slot.resident().entity());
        slot.resident().nbt().ifPresent(nbt -> tag.putString("nbt", nbt));
        slot.resident().respawnSeconds().ifPresent(seconds -> tag.putInt("respawnSeconds", seconds));
        slot.occupant().ifPresent(occupant -> tag.putUUID("occupant", occupant));
        tag.putBoolean("alive", slot.alive());
        tag.putLong("due", slot.due());
        return tag;
    }

    private static ResidentSlot slot(CompoundTag tag) {
        Resident resident = new Resident(tag.getString("entity"),
                tag.contains("nbt") ? Optional.of(tag.getString("nbt")) : Optional.empty(),
                tag.contains("respawnSeconds") ? Optional.of(tag.getInt("respawnSeconds")) : Optional.empty());
        return new ResidentSlot(tag.getString("name"), point(tag.getIntArray("marker")), tag.getInt("rotation"), resident,
                tag.hasUUID("occupant") ? Optional.of(tag.getUUID("occupant")) : Optional.empty(), tag.getBoolean("alive"),
                tag.getLong("due"));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag landmarks = new ListTag();
        for (LandmarkRecord record : index.all()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("type", record.type());
            entry.putLong("start", record.startChunk());
            entry.putIntArray("pos", array(record.position()));
            record.anchor().ifPresent(anchor -> entry.putIntArray("anchor", array(anchor)));
            entry.putBoolean("destroyed", record.destroyed());
            ListTag slots = new ListTag();
            record.slots().forEach(slot -> slots.add(save(slot)));
            entry.put("slots", slots);
            landmarks.add(entry);
        }
        tag.put("landmarks", landmarks);
        return tag;
    }

    private static LandmarkSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        LandmarkSavedData data = new LandmarkSavedData();
        for (Tag element : tag.getList("landmarks", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            Optional<Point> anchor = entry.contains("anchor") ? Optional.of(point(entry.getIntArray("anchor"))) : Optional.empty();
            data.index.register(new LandmarkRecord(entry.getString("type"), entry.getLong("start"), point(entry.getIntArray("pos")),
                    anchor, entry.getBoolean("destroyed"), entry.getList("slots", Tag.TAG_COMPOUND).stream()
                    .map(slot -> slot((CompoundTag) slot)).toList()));
        }
        return data;
    }
}
