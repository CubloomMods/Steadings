package com.steadings.features.anchor.domain.entities;

import static com.steadings.core.constants.Constants.Anchor.FIRE_SECONDS;
import static com.steadings.core.constants.Constants.Anchor.LAVA_SECONDS;
import static com.steadings.core.constants.Constants.Anchor.WITHER_TICKS;
import static com.steadings.core.constants.Constants.Mod.TICKS_PER_SECOND;

import com.steadings.core.constants.Enums.ContactType;

/**
 * What one face does to a living thing that touches it.
 *
 * @param seconds how long a burn or wither lasts
 */
public record ContactEntity(ContactType type, float damage, float seconds) {
    /** How long this type of face usually sets something alight or withers it. */
    public static float usualSeconds(ContactType type) {
        return switch (type) {
            case FIRE -> FIRE_SECONDS;
            case LAVA -> LAVA_SECONDS;
            case WITHER -> WITHER_TICKS / (float) TICKS_PER_SECOND;
            case PRICK, MAGMA, NONE -> 0.0F;
        };
    }

    /** Whether touching this face does any harm. */
    public boolean hurts() {
        return type != ContactType.NONE && damage > 0.0F;
    }
}
