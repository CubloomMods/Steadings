package com.steadings.features.landmark.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.features.anchor.domain.AnchorSettings;
import com.steadings.shared.domain.entities.PointEntity;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class TemplateCheckTest {
    private static final PointEntity KEEPABLE = new PointEntity(1, 0, 0);
    private static final TemplateCheck CHECK = TemplateCheck.usable().keeping(Set.of(KEEPABLE));

    @Nested
    @DisplayName("Method keepProblem() behaves correctly")
    class KeepProblemMethod {
        private final AnchorSettings keep = AnchorSettings.NONE.withBlock("keep");

        @Test
        void keepProblemAcceptsABlockThatCanBeKept() {
            assertEquals(Optional.empty(), CHECK.keepProblem(keep, Optional.of(KEEPABLE)));
        }

        @Test
        void keepProblemRefusesAnyOtherPosition() {
            assertTrue(CHECK.keepProblem(keep, Optional.of(new PointEntity(0, 0, 0))).isPresent());
        }

        @Test
        void keepProblemIgnoresAnAnchorThatReplacesOrHasNoPosition() {
            var other = Optional.of(new PointEntity(0, 0, 0));

            assertEquals(Optional.empty(), CHECK.keepProblem(AnchorSettings.NONE, other));
            assertEquals(Optional.empty(), CHECK.keepProblem(keep, Optional.empty()));
        }
    }
}
