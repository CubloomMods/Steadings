package com.steadings.resident;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProtectionTest {
    @Test
    void damageIsToldApartByWhoIsResponsible() {
        assertEquals(Optional.of(Protection.PLAYERS), Protection.against(true, false, true));
        assertEquals(Optional.of(Protection.PLAYERS), Protection.against(true, true, true));
        assertEquals(Optional.of(Protection.HOSTILE_MOBS), Protection.against(false, true, true));
        assertEquals(Optional.of(Protection.ENVIRONMENT), Protection.against(false, false, false));
    }

    @Test
    void aNeutralMobIsNoneOfThem() {
        assertEquals(Optional.empty(), Protection.against(false, false, true));
    }
}
