package com.steadings.features.anchor.domain.gateways;

/** The game's side of one real anchor's place in the world. */
public interface AnchorSpotGateway {
    /** The id of the block that stands there now. */
    String block();

    /**
     * Puts a block state there, without telling the neighbouring blocks. False if it could not be
     * put there.
     */
    boolean place(String state);

    /** Whether a piston is moving something through the spot, so that it cannot be judged yet. */
    boolean movingPiston();

    /** Does what the anchor's faces do to whatever touches them. */
    void touch();

    /** Marks the landmark state as changed, so that it is saved. */
    void changed();

    /** The anchor's block is gone, which destroys the landmark. */
    void lost();
}
