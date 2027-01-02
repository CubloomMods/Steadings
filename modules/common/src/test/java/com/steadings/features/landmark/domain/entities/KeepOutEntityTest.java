package com.steadings.features.landmark.domain.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.steadings.core.constants.Enums.KeepOut;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class KeepOutEntityTest {
    @Nested
    @DisplayName("Class KeepOutEntity behaves correctly")
    class KeepOutEntityClass {
        @Test
        void keepOutEntityHoldsItsOwnCopyOfTheKinds() {
            var kinds = new HashSet<>(Set.of(KeepOut.LAKES));

            var entity = new KeepOutEntity(kinds, Optional.empty());
            kinds.add(KeepOut.ORES);

            assertFalse(entity.keeps(KeepOut.ORES));
        }
    }

    @Nested
    @DisplayName("Method keeps() behaves correctly")
    class KeepsMethod {
        @Test
        void keepsEveryKindByDefault() {
            for (KeepOut kind : KeepOut.values()) {
                assertTrue(KeepOutEntity.DEFAULT.keeps(kind), kind.name());
            }
        }

        @Test
        void keepsOnlyTheListedKinds() {
            var entity = new KeepOutEntity(Set.of(KeepOut.LAKES), Optional.empty());

            assertTrue(entity.keeps(KeepOut.LAKES));
            assertFalse(entity.keeps(KeepOut.ORES));
            assertFalse(entity.keeps(KeepOut.SPRINGS));
        }
    }

    @Nested
    @DisplayName("Method marginOf() behaves correctly")
    class MarginOfMethod {
        @Test
        void marginOfGivesEachKindItsOwn() {
            assertEquals(0, KeepOutEntity.DEFAULT.marginOf(KeepOut.ORES));
            assertEquals(1, KeepOutEntity.DEFAULT.marginOf(KeepOut.SPRINGS));
            assertEquals(2, KeepOutEntity.DEFAULT.marginOf(KeepOut.LAKES));
        }

        @Test
        void marginOfGivesEveryKindTheWrittenOne() {
            var entity = new KeepOutEntity(Set.of(KeepOut.values()), Optional.of(5));

            for (KeepOut kind : KeepOut.values()) {
                assertEquals(5, entity.marginOf(kind), kind.name());
            }
        }
    }
}
