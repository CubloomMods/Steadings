package com.steadings.features.tools;

import static com.steadings.core.constants.ModConstants.TICKS_PER_SECOND;

import com.steadings.core.constants.Enums.GenerationRefusal;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.landmark.domain.Positions;
import com.steadings.features.resident.domain.ResidentSlot;
import com.steadings.shared.Point;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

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
    static boolean failed(List<String> problems, int switchedOff) {
        return switchedOff > 0
                || skipped(problems) > 0
                || problems.stream().anyMatch(problem -> problem.startsWith("could not "));
    }

    /** The first line of a validation. */
    static String summary(int loaded, List<String> problems) {
        return loaded
                + " landmark(s) can load, "
                + skipped(problems)
                + " skipped, "
                + problems.size()
                + " message(s)";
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

    /**
     * A block counted from a building's corner before it was turned, given how far from that corner
     * it now is and by how many quarter turns clockwise the building was turned.
     */
    static Point unturned(Point fromCorner, int quarterTurns) {
        int x = fromCorner.x();
        int z = fromCorner.z();
        return switch (Math.floorMod(quarterTurns, 4)) {
            case 1 -> new Point(z, fromCorner.y(), -x);
            case 2 -> new Point(-x, fromCorner.y(), -z);
            case 3 -> new Point(-z, fromCorner.y(), x);
            default -> fromCorner;
        };
    }

    /** The line that names a building's template. */
    static String template(Optional<String> id) {
        return "Template: " + id.orElse("unknown");
    }

    /** A position as a landmark file writes it. */
    static String text(Point point) {
        return "[" + point.x() + ", " + point.y() + ", " + point.z() + "]";
    }

    /** A variant's "at" for these positions, as JSON text. */
    static String at(Positions positions) {
        List<String> fields = new ArrayList<>();
        if (!positions.residents().isEmpty())
            fields.add("\"residents\": " + named(positions.residents()));
        if (!positions.loot().isEmpty()) fields.add("\"loot\": " + named(positions.loot()));
        positions.anchor().ifPresent(anchor -> fields.add("\"anchor\": " + text(anchor)));
        return "\"at\": {" + String.join(", ", fields) + "}";
    }

    /** Positions by name as a JSON object, sorted by name. */
    private static String named(Map<String, List<Point>> places) {
        return new TreeMap<>(places)
                .entrySet().stream()
                        .map(entry ->
                                "\""
                                        + entry.getKey()
                                        + "\": ["
                                        + entry.getValue().stream()
                                                .map(ToolReports::text)
                                                .collect(Collectors.joining(", "))
                                        + "]")
                        .collect(Collectors.joining(", ", "{", "}"));
    }
}
