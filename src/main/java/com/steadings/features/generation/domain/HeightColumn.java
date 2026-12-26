package com.steadings.features.generation.domain;

/** Which height of which column is remembered. */
record HeightColumn<K>(K kind, int x, int z) {}
