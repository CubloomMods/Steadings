package com.steadings.shared;

/** A value and when it was noted. */
record NotedValue<V>(V value, long when) {}
