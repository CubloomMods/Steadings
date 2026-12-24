package com.steadings.features.landmark.domain;

import static com.steadings.core.constants.LandmarkConstants.TEMPLATE_EXTENSION;

/**
 * One of the buildings a landmark can generate as.
 *
 * @param template an .nbt file in the templates folder, as a resource path
 * @param weight how likely it is compared with the others
 */
public record Variant(String template, int weight) {

    /**
     * The template without its extension. It names the structure inside the datapack, so it stays
     * the same when variants are reordered.
     */
    public String name() {
        return template.substring(0, template.length() - TEMPLATE_EXTENSION.length());
    }
}
