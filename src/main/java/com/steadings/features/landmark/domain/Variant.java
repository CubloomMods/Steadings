package com.steadings.features.landmark.domain;

import static com.steadings.core.constants.LandmarkConstants.TEMPLATE_EXTENSION;

/**
 * One of the buildings a landmark can generate as.
 *
 * @param template an .nbt file in the templates folder, or the id of an installed template
 * @param weight how likely it is compared with the others
 * @param at where things go in this building
 */
public record Variant(String template, int weight, Positions at) {
    /** A building with nothing placed in it. */
    public Variant(String template, int weight) {
        this(template, weight, Positions.NONE);
    }

    /** Whether an installed mod or datapack ships the template, so it is no file of ours. */
    public boolean installed() {
        return template.indexOf(':') >= 0;
    }

    /**
     * The template without its extension. It names the structure inside the datapack, so it stays
     * the same when variants are reordered.
     */
    public String name() {
        return installed()
                ? template
                : template.substring(0, template.length() - TEMPLATE_EXTENSION.length());
    }
}
