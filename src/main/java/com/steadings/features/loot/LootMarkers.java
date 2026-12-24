package com.steadings.features.loot;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.Optional;
import java.util.regex.Pattern;

/** A structure marks a loot container by naming it "steadings:<name>". */
public final class LootMarkers {
    public static final String PREFIX = "steadings:";
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]+");

    private LootMarkers() {}

    public static boolean validName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    /**
     * What follows "steadings:" in a custom name, saved by Minecraft as JSON text: "x" or {"text":
     * "x"}. It may not be a valid marker name, so that a mistake can be reported. Empty for any
     * other name.
     */
    public static Optional<String> marked(String customName) {
        try {
            JsonElement json = JsonParser.parseString(customName);
            if (json.isJsonObject()) json = text(json.getAsJsonObject()).orElse(null);
            if (json == null || !json.isJsonPrimitive()) return Optional.empty();
            String name = json.getAsString();
            return name.startsWith(PREFIX)
                    ? Optional.of(name.substring(PREFIX.length()))
                    : Optional.empty();
        } catch (JsonParseException unreadable) {
            return Optional.empty();
        }
    }

    /** The literal text of a component, unless other components are appended to it. */
    private static Optional<JsonElement> text(JsonObject component) {
        return component.has("extra")
                ? Optional.empty()
                : Optional.ofNullable(component.get("text"));
    }
}
