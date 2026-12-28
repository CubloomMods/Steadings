package com.steadings.features.reaction.domain.entities;

import static com.steadings.core.constants.Constants.Reaction.PLAYER;

import com.steadings.core.constants.Enums.Audience;
import com.steadings.features.reaction.domain.formatters.CommandFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** A chat line, told to the responsible player or to the whole server. */
public record SayActionEntity(
        /** A slot whose living resident is named as saying it. */
        Optional<String> speaker,
        /** What is said, with its placeholders. */
        String text,
        /** Who hears it. */
        Audience to)
        implements ActionEntity {
    /**
     * The line with its placeholders filled, or empty when it cannot be said: it has nobody to be
     * told to, or names a player when none is known.
     */
    public Optional<String> line(Optional<String> player, String landmark) {
        if (player.isEmpty() && (to == Audience.PLAYER || text.contains(PLAYER)))
            return Optional.empty();
        Map<String, String> values = new HashMap<>();
        values.put("landmark", landmark);
        player.ifPresent(name -> values.put("player", name));
        return Optional.of(CommandFormatter.fill(text, values));
    }
}
