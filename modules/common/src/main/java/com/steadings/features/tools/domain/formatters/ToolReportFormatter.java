package com.steadings.features.tools.domain.formatters;

import static com.steadings.core.constants.Constants.Generation.ROTATIONS;
import static com.steadings.core.constants.Constants.Mod.TICKS_PER_SECOND;
import static com.steadings.core.constants.Constants.Tools.NANOS_PER_MILLI;

import com.steadings.core.constants.Enums.GenerationRefusal;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.features.tools.domain.entities.TimedSpotEntity;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** What the commands for creators say, worked out without the game. */
public final class ToolReportFormatter {
    /** No instances: only static members. */
    private ToolReportFormatter() {}

    /** The landmark closest to a column, destroyed ones included. */
    public static Optional<LandmarkRecordEntity> closest(
            Collection<LandmarkRecordEntity> records, int x, int z) {
        return records.stream().min(Comparator.comparingDouble(record -> distance(record, x, z)));
    }

    /** Blocks over the ground from a column to a landmark. */
    public static double distance(LandmarkRecordEntity record, int x, int z) {
        return Math.hypot((double) record.position().x() - x, (double) record.position().z() - z);
    }

    /** What a resident slot is doing at a game time. */
    public static String state(ResidentSlotEntity slot, long now) {
        if (slot.departed()) return "left for good";
        if (slot.alive()) return "resident alive";
        if (!slot.pending()) return "empty for good";
        long ticks = slot.due() - now;
        if (ticks <= 0) return "waiting to spawn (needs its chunk loaded)";
        return "respawns in " + -Math.floorDiv(-ticks, (long) TICKS_PER_SECOND) + " s";
    }

    /**
     * How many landmark files were left out. Every problem that leaves one out says "landmark
     * skipped" after the file's name, and one file can have several.
     */
    static int skipped(List<String> problems) {
        return (int)
                problems.stream()
                        .filter(problem -> problem.contains("landmark skipped"))
                        .map(problem -> problem.substring(0, problem.indexOf(": ")))
                        .distinct()
                        .count();
    }

    /**
     * Whether a validation found that something will not generate: a landmark left out or switched
     * off, or a folder that could not be read at all.
     */
    public static boolean failed(List<String> problems, int switchedOff) {
        return switchedOff > 0
                || skipped(problems) > 0
                || problems.stream().anyMatch(problem -> problem.startsWith("could not "));
    }

    /** The first line of a validation. */
    public static String summary(int loaded, List<String> problems) {
        return loaded
                + " landmark(s) can load, "
                + skipped(problems)
                + " skipped, "
                + problems.size()
                + " message(s)";
    }

    /** Why a landmark does not generate, with what a creator can change. */
    public static String explain(GenerationRefusal reason) {
        return switch (reason) {
            case SUSPENDED -> "it is switched off in this world, see the log from when it loaded";
            case HEIGHT -> "the building would not fit in the world's height, change \"yOffset\"";
            case BIOME -> "the biome here is not in \"biomes\"";
            case TERRAIN ->
                    "the ground drops too far under it, see \"placeOn\" for buildings meant for that";
            case WATER ->
                    "there is water or lava under its middle, or it reaches into an ocean, see \"placeOn\"";
            case CROWDED -> "another landmark has the better claim: its building would overlap";
        };
    }

    /** What timing some possible spots found: how many suit, how long they took and why not. */
    public static List<String> timing(List<TimedSpotEntity> spots) {
        if (spots.isEmpty()) return List.of("No spot is offered around here.");
        long[] nanos = spots.stream().mapToLong(TimedSpotEntity::nanos).sorted().toArray();
        int middle = nanos.length / 2;
        double median =
                nanos.length % 2 == 0 ? (nanos[middle - 1] + nanos[middle]) / 2.0 : nanos[middle];
        Map<GenerationRefusal, Integer> refused = new TreeMap<>();
        spots.forEach(
                spot -> spot.refusal().ifPresent(reason -> refused.merge(reason, 1, Integer::sum)));
        int suited = spots.size() - refused.values().stream().mapToInt(Integer::intValue).sum();
        List<String> lines = new ArrayList<>();
        lines.add(spots.size() + " spots checked, " + suited + " would generate");
        lines.add(
                "Time for a spot: median "
                        + millis(median)
                        + ", slowest "
                        + millis(nanos[nanos.length - 1])
                        + ", all "
                        + millis(Arrays.stream(nanos).sum()));
        refused.forEach((reason, count) ->
                lines.add("Refused by " + reason.name().toLowerCase(Locale.ROOT) + ": " + count));
        return lines;
    }

    /** Nanoseconds written as milliseconds. */
    private static String millis(double nanos) {
        return String.format(Locale.ROOT, "%.1f ms", nanos / NANOS_PER_MILLI);
    }

    /** The first lines, and how many more there are. */
    public static List<String> capped(List<String> lines, int most) {
        if (lines.size() <= most) return lines;
        List<String> shown = new ArrayList<>(lines.subList(0, most));
        shown.add("... and " + (lines.size() - most) + " more");
        return shown;
    }

    /**
     * A block counted from a building's corner before it was turned, given how far from that corner
     * it now is and by how many quarter turns clockwise the building was turned.
     */
    public static PointEntity unturned(PointEntity fromCorner, int quarterTurns) {
        int x = fromCorner.x();
        int z = fromCorner.z();
        return switch (Math.floorMod(quarterTurns, ROTATIONS)) {
            case 1 -> new PointEntity(z, fromCorner.y(), -x);
            case 2 -> new PointEntity(-x, fromCorner.y(), -z);
            case 3 -> new PointEntity(-z, fromCorner.y(), x);
            default -> fromCorner;
        };
    }

    /** The line that names a building's template. */
    public static String template(Optional<String> id) {
        return "Template: " + id.orElse("unknown");
    }

    /** A position as a landmark file writes it. */
    public static String text(PointEntity point) {
        return "[" + point.x() + ", " + point.y() + ", " + point.z() + "]";
    }
}
