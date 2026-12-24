package com.steadings.anchor;

/**
 * How far an anchor's collision box stops short of the full block, in sixteenths. An entity has to get into the block's space to sink or
 * to be hurt, so a damaging anchor gives way by one on every side, as a cactus does, while still being drawn as a full block.
 *
 * @param side from each of the four sides
 * @param top  from the top; 16 leaves nothing to stand on
 */
public record AnchorInset(int side, int top) {
    /**
     * @param disguiseSink how far the disguise block itself stops short of the top, as soul sand does; used without a "sink" setting
     */
    public static AnchorInset of(AnchorSettings settings, int disguiseSink) {
        int contact = settings.contactDamage().orElse(0.0F) > 0.0F ? 1 : 0;
        return new AnchorInset(contact, Math.max(settings.sink().orElse(disguiseSink), contact));
    }
}
