package com.steadings.shared.domain.entities;

/** A value and when it was noted. */
public record NotedValueEntity<V>(V value, long when) {}
