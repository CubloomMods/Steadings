package com.steadings.features.landmark.generation.domain.calculators;

import static com.steadings.core.constants.Constants.Generation.PRIORITY;
import static com.steadings.core.constants.Constants.Generation.ROTATION;
import static com.steadings.core.constants.Constants.Generation.ROTATIONS;
import static com.steadings.core.constants.Constants.Generation.VARIANT;

import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;

/**
 * The random choices of one landmark at one chunk, each a pure function of the world seed, landmark
 * id and chunk. Minecraft's structure random is not used, as every structure starting in a chunk
 * gets the same one. Changing anything here moves landmarks in existing worlds.
 */
public final class PlacementCalculator {

    /** No instances: only static members. */
    private PlacementCalculator() {}

    /**
     * One of the options, each as likely as its share of the total weight. Weights are above zero.
     */
    public static <T> T variant(
            long seed,
            String landmark,
            int chunkX,
            int chunkZ,
            List<T> options,
            ToIntFunction<T> weight) {
        long total = options.stream().mapToLong(option -> weight.applyAsInt(option)).sum();
        long roll = Math.floorMod(draw(seed, landmark, chunkX, chunkZ, VARIANT), total);
        for (T option : options) {
            roll -= weight.applyAsInt(option);
            if (roll < 0) return option;
        }
        throw new IllegalArgumentException("no option has a weight");
    }

    /** Quarter turns clockwise, 0 to 3. */
    public static int quarterTurns(long seed, String landmark, int chunkX, int chunkZ) {
        return (int)
                Math.floorMod(draw(seed, landmark, chunkX, chunkZ, ROTATION), (long) ROTATIONS);
    }

    /**
     * Quarter turns clockwise a building gets: the landmark's fixed one, or else drawn. Claims on a
     * place and the building itself must agree, so both ask here.
     */
    public static int quarterTurns(
            Optional<Integer> fixed, long seed, String landmark, int chunkX, int chunkZ) {
        return fixed.orElseGet(() -> quarterTurns(seed, landmark, chunkX, chunkZ));
    }

    /** The number that decides which of two landmarks too close to each other wins. */
    public static long priority(long seed, String landmark, int chunkX, int chunkZ) {
        return draw(seed, landmark, chunkX, chunkZ, PRIORITY);
    }

    /** A number that is always the same for these inputs and looks random. */
    private static long draw(long seed, String landmark, int chunkX, int chunkZ, int purpose) {
        long value = mix(seed + purpose);
        value = mix(value ^ landmark.hashCode()); // String's hash is fixed by the Java
        // specification
        value = mix(value ^ chunkX);
        return mix(value ^ chunkZ);
    }

    /** The SplitMix64 finaliser. */
    private static long mix(long value) {
        value += 0x9E3779B97F4A7C15L;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
