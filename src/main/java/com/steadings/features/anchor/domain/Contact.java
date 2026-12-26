package com.steadings.features.anchor.domain;

import static com.steadings.core.constants.AnchorConstants.FIRE_SECONDS;
import static com.steadings.core.constants.AnchorConstants.LAVA_SECONDS;
import static com.steadings.core.constants.AnchorConstants.WITHER_TICKS;
import static com.steadings.core.constants.ModConstants.TICKS_PER_SECOND;

import com.steadings.core.constants.Enums.ContactType;

/**
 * What one face does to a living thing that touches it.
 *
 * @param seconds how long a burn or wither lasts
 */
public record Contact(ContactType type, float damage, float seconds) {
    /** A face that burns or withers for as long as its type usually does. */
    public Contact(ContactType type, float damage) {
        this(type, damage, usualSeconds(type));
    }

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
