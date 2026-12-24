package com.steadings.features.reaction.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CommandTextTest {
    @Test
    void placeholdersAreFilledOnceAndOtherBracesStay() {
        String filled =
                CommandText.fill(
                        "give {player} stick[custom_data={a:1}] {x} {other}",
                        Map.of("player", "{x}", "x", "5"));

        assertEquals("give {x} stick[custom_data={a:1}] 5 {other}", filled);
    }

    @Test
    void onlyPlayerAndUuidNeedAPlayer() {
        assertTrue(CommandText.needsPlayer("say {uuid}"));
        assertFalse(CommandText.namesPlayer("say {uuid}"));
        assertFalse(CommandText.needsPlayer("say {x}"));
    }

    @Test
    void aNameThatCouldChangeTheCommandIsNotSafe() {
        assertTrue(CommandText.safeName("Some_One1"));
        assertFalse(CommandText.safeName("@a"));
        assertFalse(CommandText.safeName("a b"));
        assertFalse(CommandText.safeName(".bedrock"));
        assertFalse(CommandText.safeName("abcdefghijklmnopq"));
    }
}
