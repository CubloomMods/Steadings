package com.steadings.instance;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShortMemoryTest {
    private final ShortMemory<String, String> memory = new ShortMemory<>(20);

    @Test
    void aValueIsGivenForItsTicksAndNoLonger() {
        memory.note("a", "who", 100);

        assertEquals(Optional.of("who"), memory.recall("a", 120));
        assertEquals(Optional.empty(), memory.recall("a", 121));
        assertEquals(Optional.empty(), memory.recall("b", 100));
    }

    @Test
    void whatIsTooOldIsDroppedAndTheRestIsKept() {
        memory.note("old", "first", 100);
        memory.note("new", "second", 110);

        memory.forgetOld(120);
        assertEquals(2, memory.size());
        memory.forgetOld(121);

        assertEquals(1, memory.size());
        assertEquals(Optional.of("second"), memory.recall("new", 121));
    }

    @Test
    void notingAgainStartsTheTicksAnew() {
        memory.note("a", "first", 100);
        memory.note("a", "second", 115);

        memory.forgetOld(130);

        assertEquals(Optional.of("second"), memory.recall("a", 130));
    }
}
