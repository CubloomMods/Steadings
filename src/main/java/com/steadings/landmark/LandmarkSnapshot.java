package com.steadings.landmark;

import java.util.List;

/** Everything one world load uses: the landmarks that will generate and what was wrong with the rest. */
public record LandmarkSnapshot(List<LoadedLandmark> landmarks, List<String> problems) {
    public LandmarkSnapshot {
        landmarks = List.copyOf(landmarks);
        problems = List.copyOf(problems);
    }
}
