package com.steadings.features.tools;

import static com.steadings.core.constants.ModConstants.TICKS_PER_SECOND;

import com.steadings.core.constants.Enums.GenerationRefusal;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.resident.domain.ResidentSlot;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** What the commands for creators say, worked out without the game. */
final class ToolReports {
    private ToolReports() {}

    /** The landmark closest to a column, destroyed ones included. */
    static Optional<LandmarkRecord> closest(Collection<LandmarkRecord> records, int x, int z) {
        return records.stream().min(Comparator.comparingDouble(record -> distance(record, x, z)));
    }

    /** Blocks over the ground from a column to a landmark. */
    static double distance(LandmarkRecord record, int x, int z) {
        return Math.hypot((double) record.position().x() - x, (double) record.position().z() - z);
    }

    /** What a resident slot is doing at a game time. */
    static String state(ResidentSlot slot, long now) {
        if (slot.departed()) return "left for good";
        if (slot.alive()) return "resident alive";
        if (!slot.pending()) return "empty for good";
        long ticks = slot.due() - now;
        if (ticks <= 0) return "waiting to spawn (needs its chunk loaded)";
        return "respawns in " + Math.ceilDiv(ticks, (long) TICKS_PER_SECOND) + " s";
    }

    /** Why a landmark does not generate, with what a creator can change. */
    static String explain(GenerationRefusal reason) {
        return switch (reason) {
            case SUSPENDED -> "it is switched off in this world, see the log from when it loaded";
            case HEIGHT -> "the building would not fit in the world's height, change \"yOffset\"";
            case BIOME -> "the biome here is not in \"biomes\"";
            case TERRAIN -> "the ground is too uneven, raise \"maxHeightDifference\"";
            case WATER -> "there is water or lava under it, set \"allowWater\" to allow that";
            case CROWDED ->
                    "another landmark has the better claim: its building would overlap, or see \"minDistance\"";
        };
    }

    /** The first lines, and how many more there are. */
    static List<String> capped(List<String> lines, int most) {
        if (lines.size() <= most) return lines;
        List<String> shown = new ArrayList<>(lines.subList(0, most));
        shown.add("... and " + (lines.size() - most) + " more");
        return shown;
    }
}
