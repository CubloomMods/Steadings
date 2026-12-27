package com.steadings.features.landmark.anchor.domain.usecases;

import com.steadings.features.anchor.domain.calculators.BlockChangeCalculator;
import com.steadings.features.anchor.domain.entities.RealAnchorEntity;

/** Settles a fallen anchor that came down. */
public final class SettleFallenAnchorUseCase {
    /**
     * Ends the fall.
     *
     * @return whether it is still the anchor, now at the new spot; when not, it is lost
     */
    public boolean execute(SettleFallenAnchorParams params) {
        RealAnchorEntity anchor = params.record().real().orElseThrow();
        params.index().land(params.record());
        if (!params.found().equals(anchor.block())
                && !BlockChangeCalculator.allows(anchor.block(), params.found())) {
            return false;
        }
        anchor.changeTo(params.found());
        params.index().relocate(params.record(), params.where());
        return true;
    }
}
