package com.steadings.shared.domain.caches;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ShortMemoryCacheTest {
    private final ShortMemoryCache<String, String> memory = new ShortMemoryCache<>(20);

    @Nested
    @DisplayName("Method recall() behaves correctly")
    class RecallMethod {
        @Test
        void recallGivesAValueForItsTicksAndNoLonger() {
            memory.note("a", "who", 100);

            assertEquals(Optional.of("who"), memory.recall("a", 120));
            assertEquals(Optional.empty(), memory.recall("a", 121));
            assertEquals(Optional.empty(), memory.recall("b", 100));
        }
    }

    @Nested
    @DisplayName("Method forgetOld() behaves correctly")
    class ForgetOldMethod {
        @Test
        void forgetOldDropsWhatIsTooOldAndKeepsTheRest() {
            memory.note("old", "first", 100);
            memory.note("new", "second", 110);

            memory.forgetOld(120);
            assertEquals(2, memory.size());
            memory.forgetOld(121);

            assertEquals(1, memory.size());
            assertEquals(Optional.of("second"), memory.recall("new", 121));
        }
    }

    @Nested
    @DisplayName("Method note() behaves correctly")
    class NoteMethod {
        @Test
        void noteStartsTheTicksAnew() {
            memory.note("a", "first", 100);
            memory.note("a", "second", 115);

            memory.forgetOld(130);

            assertEquals(Optional.of("second"), memory.recall("a", 130));
        }
    }
}
