package com.steadings.features.landmark.domain.entities;

import static com.steadings.core.constants.Constants.Landmark.TEMPLATE_EXTENSION;

/** One of the buildings a landmark can generate as. */
public record VariantEntity(
        /** An .nbt file in the templates folder, or the id of an installed template. */
        String template,
        /** How likely it is compared with the others. */
        int weight,
        /** Where things go in this building. */
        PositionsEntity at) {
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
