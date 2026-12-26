package com.steadings.shared;

/** An item and the time it is due. */
record DueEntry<T>(long due, T item) {}
