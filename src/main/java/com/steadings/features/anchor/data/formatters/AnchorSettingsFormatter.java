package com.steadings.features.anchor.data.formatters;

import com.google.gson.JsonObject;
import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.domain.entities.ContactEntity;
import java.util.Locale;

/** Writes anchor settings in the form {@link AnchorSettingsParser#saved} reads back. */
public final class AnchorSettingsFormatter {
    /** No instances: only static members. */
    private AnchorSettingsFormatter() {}

    /**
     * The settings as JSON text; absent values are left out, so no settings give an empty object.
     */
    public static String json(AnchorSettingsEntity settings) {
        JsonObject json = new JsonObject();
        settings.block().ifPresent(value -> json.addProperty("block", value));
        settings.hardness().ifPresent(value -> json.addProperty("hardness", value));
        settings.blastResistance().ifPresent(value -> json.addProperty("blastResistance", value));
        settings.tool()
                .ifPresent(
                        value -> json.addProperty("tool", value.name().toLowerCase(Locale.ROOT)));
        settings.light().ifPresent(value -> json.addProperty("light", value));
        settings.soundsLike().ifPresent(value -> json.addProperty("soundsLike", value));
        settings.ambientSound().ifPresent(value -> json.addProperty("ambientSound", value));
        settings.particle().ifPresent(value -> json.addProperty("particle", value));
        if (!settings.contact().isEmpty()) {
            JsonObject faces = new JsonObject();
            settings.contact()
                    .forEach((side, what) -> {
                        JsonObject face = new JsonObject();
                        face.addProperty("type", what.type().name().toLowerCase(Locale.ROOT));
                        face.addProperty("damage", what.damage());
                        if (what.seconds() != ContactEntity.usualSeconds(what.type()))
                            face.addProperty("seconds", what.seconds());
                        faces.add(side.name().toLowerCase(Locale.ROOT), face);
                    });
            json.add("contact", faces);
        }
        settings.sink().ifPresent(value -> json.addProperty("sink", value));
        settings.drops().ifPresent(value -> json.addProperty("drops", value));
        settings.flammable().ifPresent(value -> json.addProperty("flammable", value));
        settings.quicksand().ifPresent(value -> json.addProperty("quicksand", value));
        settings.ambienceRange().ifPresent(value -> json.addProperty("ambienceRange", value));
        settings.ambienceRate().ifPresent(value -> json.addProperty("ambienceRate", value));
        return json.toString();
    }
}
