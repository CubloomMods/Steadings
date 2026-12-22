package com.steadings.resident;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResidentsConfigTest {
    private static ResidentsConfig parse(String json) {
        return ResidentsConfig.parse(JsonParser.parseString(json).getAsJsonObject());
    }

    @Test
    void aResidentIsReadWithItsEntityAndNbt() {
        var c = parse("{\"residents\": {\"trainer\": {\"entity\": \"mod:npc\", \"nbt\": {\"Age\": 3}}}}");
        assertEquals("mod:npc", c.residents().get("trainer").entity());
        assertEquals(3, c.residents().get("trainer").nbt().get("Age").getAsInt());
        assertTrue(c.problems().isEmpty());
    }

    @Test
    void nbtIsOptional() {
        var c = parse("{\"residents\": {\"trainer\": {\"entity\": \"mod:npc\"}}}");
        assertTrue(c.residents().get("trainer").nbt().entrySet().isEmpty());
    }

    @Test
    void anEmptyFileTheSampleAndANullRootHaveNobody() {
        assertTrue(parse("{}").residents().isEmpty());
        assertTrue(parse(ResidentsConfig.SAMPLE).residents().isEmpty());
        assertTrue(ResidentsConfig.parse(null).residents().isEmpty());
    }

    @Test
    void aMalformedEntryIsSkippedAndReportedWithoutLosingTheOthers() {
        var c = parse("{\"residents\": {\"good\": {\"entity\": \"a:b\"}, \"noEntity\": {}, \"text\": \"x\", \"BAD NAME\": {\"entity\": \"a:b\"}}}");
        assertEquals(java.util.Set.of("good"), c.residents().keySet());
        assertEquals(3, c.problems().size());
    }

    @Test
    void residentsThatIsNotAnObjectIsIgnored() {
        assertTrue(parse("{\"residents\": [1, 2]}").residents().isEmpty());
    }

    @Test
    void anEntityThatIsNotAStringIsReportedNotThrown() {
        var c = parse("{\"residents\": {\"a\": {\"entity\": {\"x\": 1}}}}");
        assertTrue(c.residents().isEmpty());
        assertEquals(1, c.problems().size());
    }

    @Test
    void anEntityThatIsNotAStringOrIsBlankIsReported() {
        for (String bad : new String[]{"5", "true", "null", "\"\"", "\"  \""}) {
            var c = parse("{\"residents\": {\"a\": {\"entity\": " + bad + "}}}");
            assertTrue(c.residents().isEmpty(), bad);
            assertEquals(1, c.problems().size(), bad);
        }
    }

    @Test
    void nbtThatIsNotAnObjectIsReportedAndTheSlotIsSkipped() {
        var c = parse("{\"residents\": {\"a\": {\"entity\": \"m:n\", \"nbt\": \"x\"}}}");
        assertTrue(c.residents().isEmpty());
        assertEquals("slot 'a': \"nbt\" must be an object", c.problems().get(0));
    }

    @Test
    void aSlotThatIsNullIsReported() {
        var c = parse("{\"residents\": {\"a\": null}}");
        assertEquals(1, c.problems().size());
    }

    @Test
    void theProblemsNameTheSlot() {
        var c = parse("{\"residents\": {\"BAD\": {\"entity\": \"a:b\"}}}");
        assertTrue(c.problems().get(0).startsWith("slot 'BAD'"));
    }

    @Test
    void aKeyMayNameALandmarkAndASlot() {
        var c = parse("{\"residents\": {\"ruin/trainer\": {\"entity\": \"a:b\"}, \"a/b/c\": {\"entity\": \"a:b\"}}}");
        assertEquals(java.util.Set.of("ruin/trainer"), c.residents().keySet());
        assertEquals(1, c.problems().size());
    }
}
