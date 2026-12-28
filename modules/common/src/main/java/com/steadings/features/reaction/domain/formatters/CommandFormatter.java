package com.steadings.features.reaction.domain.formatters;

import static com.steadings.core.constants.Constants.Reaction.COMMAND_PLACEHOLDER;
import static com.steadings.core.constants.Constants.Reaction.PLAYER;
import static com.steadings.core.constants.Constants.Reaction.SAFE_PLAYER_NAME;
import static com.steadings.core.constants.Constants.Reaction.UUID_OF_PLAYER;

import java.util.Map;
import java.util.regex.Matcher;

/** The placeholders of a reaction command. */
public final class CommandFormatter {

    /** No instances: only static members. */
    private CommandFormatter() {}

    /** Whether the command uses the player's name. */
    public static boolean namesPlayer(String command) {
        return command.contains(PLAYER);
    }

    /** Whether the command cannot run without knowing the player. */
    public static boolean needsPlayer(String command) {
        return command.contains(PLAYER) || command.contains(UUID_OF_PLAYER);
    }

    /**
     * Whether a name can go into a command without changing what the command does. Mods may allow
     * names Minecraft does not.
     */
    public static boolean safeName(String name) {
        return SAFE_PLAYER_NAME.matcher(name).matches();
    }

    /**
     * Fills every placeholder there is a value for, in one pass, so that a value is never read as a
     * placeholder.
     */
    public static String fill(String command, Map<String, String> values) {
        Matcher matcher = COMMAND_PLACEHOLDER.matcher(command);
        StringBuilder filled = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(
                    filled,
                    Matcher.quoteReplacement(
                            values.getOrDefault(matcher.group(1), matcher.group())));
        }
        matcher.appendTail(filled);
        return filled.toString();
    }
}
