package com.steadings.features.world.usecases;

import com.steadings.features.instance.RealAnchor;
import com.steadings.features.instance.RealBlockChanges;

/** Looks at a real anchor, which is an ordinary block and says nothing when it goes. */
public final class CheckRealAnchorUseCase {
    /**
     * Keeps the anchor's block, follows what it turned into by itself, or reports it lost. The
     * first time, the block world generation was to put there is restored before anything is
     * judged.
     */
    public void execute(CheckRealAnchorParams params) {
        RealAnchor anchor = params.anchor();
        AnchorSpot spot = params.spot();
        if (anchor.unplaced().isPresent() && !restore(anchor, spot)) return;
        String found = spot.block();
        if (found.equals(anchor.block())) {
            spot.touch();
        } else if (RealBlockChanges.allows(anchor.block(), found)) {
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
    private boolean restore(RealAnchor anchor, AnchorSpot spot) {
        boolean there =
                spot.block().equals(anchor.block())
                        || anchor.unplaced().map(spot::place).orElse(false);
        if (!there) return false;
        anchor.placed();
        spot.changed();
        return true;
    }
}
