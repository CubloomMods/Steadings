package com.steadings.features.reaction.domain;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * What one generated landmark remembers for its reactions: standing, what has fired for good, what
 * is cooling down and whom it brought in.
 */
public final class LandmarkMemory {
    /** One rule, for one player or, without one, for the whole landmark. */
    public record Mark(String rule, Optional<UUID> player) {}

    private final Map<UUID, Integer> standings = new LinkedHashMap<>();
    private final Set<Mark> used = new LinkedHashSet<>();
    private final Map<Mark, Long> cooling = new LinkedHashMap<>();
    private final Map<UUID, Reinforcement> brought = new LinkedHashMap<>();

    /** A player's standing with this landmark, 0 at first. */
    public int standing(UUID player) {
        return standings.getOrDefault(player, 0);
    }

    /** Changes a player's standing, staying within its limits. */
    public void favor(UUID player, int amount) {
        favor(player, amount, Limits.USUAL);
    }

    /** Changes a player's standing, staying within a landmark's limits. */
    public void favor(UUID player, int amount, Limits limits) {
        setStanding(player, Standing.add(standing(player), amount, limits));
    }

    /** Also how a saved standing comes back. */
    public void setStanding(UUID player, int standing) {
        if (standing == 0) standings.remove(player);
        else standings.put(player, standing);
    }

    /** Whether a once-only mark was already used. */
    public boolean used(Mark mark) {
        return used.contains(mark);
    }

    /** Uses up a once-only mark. */
    public void use(Mark mark) {
        used.add(mark);
    }

    /** Whether a rule's cooldown is still running. */
    public boolean cooling(Mark mark, long now) {
        return cooling.getOrDefault(mark, 0L) > now;
    }

    /** Starts a cooldown that ends at a game time. */
    public void cool(Mark mark, long until) {
        cooling.put(mark, until);
    }

    /** Drops the cooldowns that have run out, so that they do not pile up in the save. */
    public void forgetCooled(long now) {
        cooling.values().removeIf(until -> until <= now);
    }

    /** A copy of every player's standing, for saving. */
    public Map<UUID, Integer> standings() {
        return Map.copyOf(standings);
    }

    /** A copy of the used marks, for saving. */
    public Set<Mark> used() {
        return new LinkedHashSet<>(used);
    }

    /** A copy of the running cooldowns, for saving. */
    public Map<Mark, Long> coolingDown() {
        return new LinkedHashMap<>(cooling);
    }

    /** The reinforcement with an entity id. */
    public Optional<Reinforcement> reinforcement(UUID id) {
        return Optional.ofNullable(brought.get(id));
    }

    /** Counts one against the limits, or updates what is known of it. */
    public void count(Reinforcement reinforcement) {
        brought.put(reinforcement.id(), reinforcement);
    }

    /** Frees a reinforcement's place, and says whether there was one. */
    public boolean forget(UUID id) {
        return brought.remove(id) != null;
    }

    /**
     * Adds one whose place is reserved. Only a clean refusal frees the place: after an error the
     * one may well be in the world, so it stays counted. One that turns out not to be there is
     * dropped later, like any that vanished.
     *
     * @param add puts it into the world, saying whether it was accepted; what it throws is passed
     *     on
     * @return whether it was accepted
     */
    public boolean arrive(UUID id, BooleanSupplier add) {
        boolean accepted = add.getAsBoolean();
        if (!accepted) forget(id);
        return accepted;
    }

    /** Every reinforcement that holds a place. */
    public List<Reinforcement> reinforcements() {
        return List.copyOf(brought.values());
    }

    /** How many reinforcements of one action hold a place. */
    public int countOf(String group) {
        return (int) brought.values().stream().filter(one -> one.group().equals(group)).count();
    }

    /**
     * @return how many of this action's may still be brought
     */
    public int room(String group, int maxAlive, int landmarkLimit) {
        return Math.max(0, Math.min(maxAlive - countOf(group), landmarkLimit - brought.size()));
    }

    /**
     * @return puts everything back as it is now, for when what follows could not be saved
     */
    public Runnable restorePoint() {
        Map<UUID, Integer> standingsNow = new LinkedHashMap<>(standings);
        Set<Mark> usedNow = used();
        Map<Mark, Long> coolingNow = coolingDown();
        Map<UUID, Reinforcement> broughtNow = new LinkedHashMap<>(brought);
        return () -> {
            standings.clear();
            standings.putAll(standingsNow);
            used.clear();
            used.addAll(usedNow);
            cooling.clear();
            cooling.putAll(coolingNow);
            brought.clear();
            brought.putAll(broughtNow);
        };
    }
}
