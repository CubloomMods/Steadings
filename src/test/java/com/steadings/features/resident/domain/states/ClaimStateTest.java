package com.steadings.features.resident.domain.states;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ClaimStateTest {
    private final ClaimState<String> claim = new ClaimState<>();

    @Nested
    @DisplayName("Method release() behaves correctly")
    class ReleaseMethod {
        @Test
        void releaseAllowsClearingWhatIsStillThereAsClaimed() {
            String mine = claim.claim("a");

            assertTrue(claim.release(Optional.of(mine)));
        }

        @Test
        void releaseLeavesWhatSomeoneElseWroteEvenIfEqual() {
            claim.claim("a");

            assertFalse(claim.release(Optional.of(new String("a"))));
        }

        @Test
        void releaseFindsNothingToClearForAnEmptyPlaceOrNoClaim() {
            claim.claim("a");

            assertFalse(claim.release(Optional.empty()));
            assertFalse(claim.release(Optional.of("a")));
        }
    }
}
