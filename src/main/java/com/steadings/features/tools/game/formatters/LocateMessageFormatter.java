package com.steadings.features.tools.game.formatters;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceLocation;

/** What a search says in chat, in the words of {@code /locate}. */
public final class LocateMessageFormatter {
    /** No instances: only static members. */
    private LocateMessageFormatter() {}

    /** Blocks between two places, height aside. */
    public static int distance(BlockPos from, BlockPos found) {
        long dx = found.getX() - (long) from.getX();
        long dz = found.getZ() - (long) from.getZ();
        return (int) Math.sqrt((double) (dx * dx + dz * dz));
    }

    /** Where the landmark is, with coordinates that suggest the teleport. */
    public static Component found(ResourceLocation id, BlockPos from, BlockPos found) {
        Component coordinates =
                ComponentUtils.wrapInSquareBrackets(
                                Component.translatable(
                                        "chat.coordinates", found.getX(), "~", found.getZ()))
                        .withStyle(style ->
                                style.withColor(ChatFormatting.GREEN)
                                        .withClickEvent(
                                                new ClickEvent(
                                                        ClickEvent.Action.SUGGEST_COMMAND,
                                                        "/tp @s "
                                                                + found.getX()
                                                                + " ~ "
                                                                + found.getZ()))
                                        .withHoverEvent(
                                                new HoverEvent(
                                                        HoverEvent.Action.SHOW_TEXT,
                                                        Component.translatable(
                                                                "chat.coordinates.tooltip"))));
        return Component.translatable(
                "commands.locate.structure.success",
                id.toString(),
                coordinates,
                distance(from, found));
    }

    /** That a search ended without one. */
    public static Component notFound(ResourceLocation id) {
        return Component.translatableEscape("commands.locate.structure.not_found", id.toString())
                .withStyle(ChatFormatting.RED);
    }
}
