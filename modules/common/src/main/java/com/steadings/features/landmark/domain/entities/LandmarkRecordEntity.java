package com.steadings.features.landmark.domain.entities;

import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.reaction.domain.entities.LandmarkMemoryEntity;
import com.steadings.features.reaction.domain.entities.ReactionsEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.List;
import java.util.Optional;

/**
 * One generated landmark. Its type and start chunk identify it within a dimension, because
 * Minecraft starts a structure at most once in a chunk. Destruction is permanent.
 */
public final class LandmarkRecordEntity {
    /** The structure id of the landmark. */
    private final String type;

    /** The chunk its structure starts in. */
    private final long startChunk;

    /** Where the landmark is. */
    private PointEntity position;

    /** The block whose loss destroys it, when it has one. */
    private Optional<PointEntity> anchor;

    /** Its resident slots. */
    private final List<ResidentSlotEntity> slots;

    /** Whether it was destroyed. */
    private boolean destroyed;

    /** The anchor with settings, when it has one. */
    private Optional<RealAnchorEntity> real = Optional.empty();

    /** What it does about what happens to it. */
    private final ReactionsEntity reactions;

    /** The template it was built from, if known. */
    private Optional<String> template = Optional.empty();

    /** Where no monster spawns naturally, when its file asked for that. */
    private Optional<GuardedAreaEntity> guarded = Optional.empty();

    /** Its standing, used marks, cooldowns and reinforcements. */
    private final LandmarkMemoryEntity memory = new LandmarkMemoryEntity();

    /** A landmark as generated or as read back from the save. */
    public LandmarkRecordEntity(
            String type,
            long startChunk,
            PointEntity position,
            Optional<PointEntity> anchor,
            boolean destroyed,
            List<ResidentSlotEntity> slots,
            ReactionsEntity reactions) {
        this.reactions = reactions;
        this.type = type;
        this.startChunk = startChunk;
        this.position = position;
        this.anchor = anchor;
        this.destroyed = destroyed;
        this.slots = List.copyOf(slots);
    }

    /** The landmark's id. */
    public String type() {
        return type;
    }

    /** The id of the template it was built from, when the save names it. */
    public Optional<String> template() {
        return template;
    }

    /** Records which template it was built from. */
    public void builtFrom(String id) {
        template = Optional.of(id);
    }

    /** The chunk the landmark starts in, which identifies it together with its type. */
    public long startChunk() {
        return startChunk;
    }

    /** The anchor, or the middle of a landmark that has none. */
    public PointEntity position() {
        return position;
    }

    /** Where the anchor is, when the template has one. */
    public Optional<PointEntity> anchor() {
        return anchor;
    }

    /** Whether the anchor was removed. It never becomes false again. */
    public boolean destroyed() {
        return destroyed;
    }

    /** The resident slots, one for each resident and position. */
    public List<ResidentSlotEntity> slots() {
        return slots;
    }

    /**
     * The slot of a resident at a position. Both are needed: different residents may share a
     * position, and one resident may have several.
     */
    public Optional<ResidentSlotEntity> slot(String name, PointEntity position) {
        return slots.stream()
                .filter(slot -> slot.name().equals(name) && slot.position().equals(position))
                .findFirst();
    }

    /** The rules the landmark was generated with. */
    public ReactionsEntity reactions() {
        return reactions;
    }

    /** Standing, used marks, cooldowns and reinforcements. */
    public LandmarkMemoryEntity memory() {
        return memory;
    }

    /** Present when the anchor is an ordinary block. Set before the landmark is indexed. */
    public Optional<RealAnchorEntity> real() {
        return real;
    }

    /** Records that the anchor is an ordinary block, which has to be watched. */
    public void anchoredBy(RealAnchorEntity anchor) {
        real = Optional.of(anchor);
    }

    /** Where no monster spawns naturally. Set before the landmark is indexed. */
    public Optional<GuardedAreaEntity> guarded() {
        return guarded;
    }

    /** Records where no monster is to spawn. */
    public void guard(GuardedAreaEntity area) {
        guarded = Optional.of(area);
    }

    /** The landmark is wherever its anchor is. */
    public void moveAnchor(PointEntity to) {
        anchor = Optional.of(to);
        position = to;
    }

    /** Nobody comes to a destroyed landmark; whoever is there stays. */
    public void destroy() {
        destroyed = true;
        slots.forEach(ResidentSlotEntity::cancel);
    }
}
