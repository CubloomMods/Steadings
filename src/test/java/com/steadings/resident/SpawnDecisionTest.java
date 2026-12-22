package com.steadings.resident;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class SpawnDecisionTest {
    private static ResidentsConfig config(String slot, String entity) {
        return new ResidentsConfig(Map.of(slot, new Resident(entity, new JsonObject())), List.of());
    }

    @Test
    void aConfiguredSlotSpawnsItsResident() {
        var d = assertInstanceOf(SpawnDecision.Spawn.class, SpawnDecision.decide("trainer", config("trainer", "mod:npc")));
        assertEquals("mod:npc", d.resident().entity());
    }

    @Test
    void anUnconfiguredSlotSpawnsNobody() {
        assertEquals(new SpawnDecision.NotConfigured("trainer"), SpawnDecision.decide("trainer", config("other", "mod:npc")));
        assertEquals(new SpawnDecision.NotConfigured("trainer"), SpawnDecision.decide("trainer", new ResidentsConfig(Map.of(), List.of())));
    }

    @Test
    void anEntityIdWithoutANamespaceIsRefused() {
        assertEquals(new SpawnDecision.BadEntity("trainer", "npc"), SpawnDecision.decide("trainer", config("trainer", "npc")));
    }

    @Test
    void anEntityIdWithCapitalsOrSpacesIsRefused() {
        assertInstanceOf(SpawnDecision.BadEntity.class, SpawnDecision.decide("t", config("t", "Mod:Npc")));
        assertInstanceOf(SpawnDecision.BadEntity.class, SpawnDecision.decide("t", config("t", "mod:a b")));
    }

    @Test
    void namespacedIdsWithPathsAreAccepted() {
        assertInstanceOf(SpawnDecision.Spawn.class, SpawnDecision.decide("t", config("t", "mushoku_tensei:ghislaine")));
        assertInstanceOf(SpawnDecision.Spawn.class, SpawnDecision.decide("t", config("t", "a.b-c:d/e_f")));
    }

    @Test
    void malformedIdsAreRefused() {
        for (String bad : new String[]{"a:b:c", ":b", "a:", ""}) {
            assertInstanceOf(SpawnDecision.BadEntity.class, SpawnDecision.decide("t", config("t", bad)), bad);
        }
    }

    @Test
    void theNbtOfTheResidentIsPassedThrough() {
        var nbt = new JsonObject();
        nbt.addProperty("Age", 5);
        var cfg = new ResidentsConfig(Map.of("t", new Resident("m:n", nbt)), List.of());
        var spawn = assertInstanceOf(SpawnDecision.Spawn.class, SpawnDecision.decide("t", cfg));
        assertEquals(5, spawn.resident().nbt().get("Age").getAsInt());
    }

    @Test
    void aLandmarkKeyWinsOverThePlainSlotInThatLandmarkOnly() {
        var cfg = new ResidentsConfig(Map.of("trainer", new Resident("m:plain", new JsonObject()),
                "ruin/trainer", new Resident("m:ghost", new JsonObject())), List.of());
        assertEquals("m:ghost", assertInstanceOf(SpawnDecision.Spawn.class, SpawnDecision.decide("ruin", "trainer", cfg)).resident().entity());
        assertEquals("m:plain", assertInstanceOf(SpawnDecision.Spawn.class, SpawnDecision.decide("hall", "trainer", cfg)).resident().entity());
        assertEquals("m:plain", assertInstanceOf(SpawnDecision.Spawn.class, SpawnDecision.decide("trainer", cfg)).resident().entity());
    }

    @Test
    void aLandmarkWithoutAnEntryAndNoPlainSlotHasNobody() {
        var cfg = new ResidentsConfig(Map.of("ruin/trainer", new Resident("m:ghost", new JsonObject())), List.of());
        assertEquals(new SpawnDecision.NotConfigured("trainer"), SpawnDecision.decide("hall", "trainer", cfg));
    }
}
