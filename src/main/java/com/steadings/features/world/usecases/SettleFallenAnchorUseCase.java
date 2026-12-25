package com.steadings.features.world.usecases;

import com.steadings.features.instance.RealAnchor;
import com.steadings.features.instance.RealBlockChanges;

/** Decides what a falling anchor became once it stopped falling. */
public final class SettleFallenAnchorUseCase {
    /**
     * Ends the fall.
     *
     * @return whether it is still the anchor, now at the new spot; when not, it is lost
     */
    public boolean execute(SettleFallenAnchorParams params) {
        RealAnchor anchor = params.record().real().orElseThrow();
        params.index().land(params.record());
        if (!params.found().equals(anchor.block())
                && !RealBlockChanges.allows(anchor.block(), params.found())) {
            return false;
        }
        anchor.changeTo(params.found());
        params.index().relocate(params.record(), params.where());
        return true;
    }
}
