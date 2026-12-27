package com.steadings.features.anchor.domain.usecases;

import com.steadings.features.anchor.domain.calculators.BlockChangeCalculator;
import com.steadings.features.anchor.domain.entities.RealAnchorEntity;
import com.steadings.features.anchor.domain.gateways.AnchorSpotGateway;

/** Checks what became of the block of an anchor with settings. */
public final class CheckRealAnchorUseCase {
    /**
     * Keeps the anchor's block, follows what it turned into by itself, or reports it lost. The
     * first time, the block world generation was to put there is restored before anything is
     * judged.
     */
    public void execute(CheckRealAnchorParams params) {
        RealAnchorEntity anchor = params.anchor();
        AnchorSpotGateway spot = params.spot();
        if (anchor.unplaced().isPresent() && !restore(anchor, spot)) return;
        String found = spot.block();
        if (found.equals(anchor.block())) {
            spot.touch();
        } else if (BlockChangeCalculator.allows(anchor.block(), found)) {
            anchor.changeTo(found);
            spot.changed();
        } else if (!spot.movingPiston()) {
            spot.lost();
        }
    }

    /**
     * Puts the block back if something else, such as an ore vein, was generated over it. False if
     * it could not be put there, which leaves the anchor unplaced: it is not judged, and the next
     * look tries again.
     */
    private boolean restore(RealAnchorEntity anchor, AnchorSpotGateway spot) {
        boolean there =
                spot.block().equals(anchor.block())
                        || anchor.unplaced().map(spot::place).orElse(false);
        if (!there) return false;
        anchor.placed();
        spot.changed();
        return true;
    }
}
