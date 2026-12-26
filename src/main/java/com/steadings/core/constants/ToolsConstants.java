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

    /** Name of the position command's coordinates argument. */
    public static final String POSITION_ARGUMENT = "pos";

    /** Name of the convert command's template argument. */
    public static final String TEMPLATE_ARGUMENT = "template";

    /** How far the position command looks for the block asked about. */
    public static final double LOOK_DISTANCE = 20;

    private ToolsConstants() {}
}
