package com.steadings.features.anchor;

/** What one face does to a living thing that touches it. */
public record Contact(ContactType type, float damage) {
    public boolean hurts() {
        return type != ContactType.NONE && damage > 0.0F;
    }
}
