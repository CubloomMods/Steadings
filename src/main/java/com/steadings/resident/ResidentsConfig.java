package com.steadings.resident;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * config/steadings/residents.json: which entity stands in each resident slot of a structure.
 * <pre>{"residents": {"trainer": {"entity": "mod:some_npc", "nbt": {"CustomName": "..."}}}}</pre>
 * A key may also name one landmark ("training_hall/trainer"): that resident wins over the plain slot in that landmark only, so two buildings
 * that share a slot name can have different residents. A slot that is not listed has nobody. A malformed entry is skipped and reported in `problems`, so one typo never loses the others.
 */
public record ResidentsConfig(Map<String, Resident> residents, List<String> problems) {
    public static final String SAMPLE = """
            {
              "residents": {}
            }
            """;

    public static ResidentsConfig parse(JsonObject root) {
        Map<String, Resident> out = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();
        if (root != null && root.has("residents") && root.get("residents").isJsonObject()) {
            for (Map.Entry<String, JsonElement> slot : root.getAsJsonObject("residents").entrySet()) {
                String name = slot.getKey();
                if (!Markers.validKey(name)) {
                    problems.add("slot '" + name + "': names use lower case letters, digits and underscores, optionally as landmark/slot");
                } else if (!slot.getValue().isJsonObject()) {
                    problems.add("slot '" + name + "': needs an object with an \"entity\" id");
                } else {
                    JsonObject o = slot.getValue().getAsJsonObject();
                    if (!o.has("entity") || !o.get("entity").isJsonPrimitive() || !o.getAsJsonPrimitive("entity").isString()
                            || o.get("entity").getAsString().isBlank()) {
                        problems.add("slot '" + name + "': \"entity\" must be an id such as \"mod:name\"");
                    } else if (o.has("nbt") && !o.get("nbt").isJsonObject()) {
                        problems.add("slot '" + name + "': \"nbt\" must be an object");
                    } else {
                        JsonObject nbt = o.has("nbt") ? o.getAsJsonObject("nbt") : new JsonObject();
                        out.put(name, new Resident(o.get("entity").getAsString(), nbt));
                    }
                }
            }
        }
        return new ResidentsConfig(Map.copyOf(out), List.copyOf(problems));
    }
}
