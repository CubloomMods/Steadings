package com.steadings.features.landmark.domain.entities;

/** Which height of which column is remembered. */
public record HeightColumnEntity<K>(K kind, int x, int z) {}
