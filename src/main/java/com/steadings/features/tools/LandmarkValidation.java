package com.steadings.features.tools;

import java.util.List;

/** How many landmarks can load, and everything found wrong. */
record LandmarkValidation(int loaded, List<String> problems) {
    LandmarkValidation {
        problems = List.copyOf(problems);
    }
}
