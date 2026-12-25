package com.steadings.core.constants;

/** Named values of the commands for creators. */
public final class ToolsConstants {
    /** Permission level needed to run the commands for creators. */
    public static final int TOOLS_PERMISSION = 2;

    /** The most problems or slots one command writes to chat. */
    public static final int MAX_REPORT_LINES = 20;

    /** Name of the check command's landmark argument. */
    public static final String CHECK_ARGUMENT = "landmark";

    /** The system property that makes a server validate and exit. */
    public static final String VALIDATE_PROPERTY = "steadings.validate";

    private ToolsConstants() {}
}
