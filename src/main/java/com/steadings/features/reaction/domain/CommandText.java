package com.steadings.features.reaction.domain;

import static com.steadings.core.constants.ReactionConstants.PLAYER;
import static com.steadings.core.constants.ReactionConstants.UUID_OF_PLAYER;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The placeholders of a reaction command. */
public final class CommandText {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(player|uuid|x|y|z|dimension)}");
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private CommandText() {}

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
        return NAME.matcher(name).matches();
    }

    /**
     * Fills every placeholder there is a value for, in one pass, so that a value is never read as a
     * placeholder.
     */
    public static String fill(String command, Map<String, String> values) {
        Matcher matcher = PLACEHOLDER.matcher(command);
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
