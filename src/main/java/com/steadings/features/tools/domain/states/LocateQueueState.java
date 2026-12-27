package com.steadings.features.tools.domain.states;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** The searches waiting for their turn, at most one for each player. */
public final class LocateQueueState<S> {
    /** Each player's search, the next to have a turn first. */
    private final Map<UUID, S> searches = new LinkedHashMap<>();

    /** Puts a player's search in the queue, in place of any they had. */
    public void put(UUID player, S search) {
        searches.put(player, search);
    }

    /** Takes a player's search out of the queue, when they have one. */
    public Optional<S> remove(UUID player) {
        return Optional.ofNullable(searches.remove(player));
    }

    /** The player whose turn it is, who goes to the back of the queue. */
    public Optional<Map.Entry<UUID, S>> next() {
        if (searches.isEmpty()) return Optional.empty();
        Map.Entry<UUID, S> first = searches.entrySet().iterator().next();
        Map.Entry<UUID, S> turn = Map.entry(first.getKey(), first.getValue());
        searches.remove(turn.getKey());
        searches.put(turn.getKey(), turn.getValue());
        return Optional.of(turn);
    }

    /** The players with a search, as they are now. */
    public List<UUID> players() {
        return List.copyOf(searches.keySet());
    }

    /** Whether no player has a search. */
    public boolean isEmpty() {
        return searches.isEmpty();
    }
}
