package com.steadings.resident;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClaimTest {
    private final Claim<String> claim = new Claim<>();

    @Test
    void whatIsStillThereAsClaimedMayBeCleared() {
        String mine = claim.claim("a");

        assertTrue(claim.release(Optional.of(mine)));
    }

    @Test
    void whatSomeoneElseWroteSinceIsLeftAloneEvenIfEqual() {
        claim.claim("a");

        assertFalse(claim.release(Optional.of(new String("a"))));
    }

    @Test
    void anEmptyPlaceOrNoClaimIsNothingToClear() {
        claim.claim("a");

        assertFalse(claim.release(Optional.empty()));
        assertFalse(claim.release(Optional.of("a")));
    }
}
