package com.steadings.features.resident.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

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
