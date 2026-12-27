package com.steadings.features.landmark.domain.repositories;

import com.steadings.features.landmark.domain.states.LandmarkIndexState;

/** The landmarks of one dimension, as other features read and change them. */
public interface LandmarkRepository {
    /** The landmarks of this dimension. */
    LandmarkIndexState index();

    /** Says that something changed, so that the next save of the world writes it. */
    void setDirty();

    /**
     * Writes this dimension's landmark state now.
     *
     * @return whether it reached the disk
     */
    boolean commit();
}
