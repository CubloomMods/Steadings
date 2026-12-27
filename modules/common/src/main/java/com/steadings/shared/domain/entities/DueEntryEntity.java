package com.steadings.shared.domain.entities;

/** An item and the time it is due. */
public record DueEntryEntity<T>(long due, T item) {}
