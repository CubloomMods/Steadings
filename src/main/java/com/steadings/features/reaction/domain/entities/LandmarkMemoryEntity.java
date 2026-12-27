package com.steadings.features.reaction.domain.entities;

import com.steadings.features.reaction.domain.calculators.StandingCalculator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** What a landmark remembers about players and reinforcements. */
public final class LandmarkMemoryEntity {

    /** Each player's standing. */
    private final Map<UUID, Integer> standings = new LinkedHashMap<>();

    /** The once-only marks already used. */
    private final Set<RuleMarkEntity> used = new LinkedHashSet<>();

    /** The game time each cooldown ends. */
    private final Map<RuleMarkEntity, Long> cooling = new LinkedHashMap<>();

    /** The reinforcements alive or about to arrive, by entity. */
    private final Map<UUID, ReinforcementEntity> brought = new LinkedHashMap<>();

    /** A player's standing with this landmark, 0 at first. */
    public int standing(UUID player) {
        return standings.getOrDefault(player, 0);
    }

    /** Changes a player's standing, staying within a landmark's limits. */
    public void favor(UUID player, int amount, LimitsEntity limits) {
        setStanding(player, StandingCalculator.add(standing(player), amount, limits));
    }

    /** Also how a saved standing comes back. */
    public void setStanding(UUID player, int standing) {
        if (standing == 0) standings.remove(player);
        else standings.put(player, standing);
    }

    /** Whether a once-only mark was already used. */
    public boolean used(RuleMarkEntity mark) {
        return used.contains(mark);
    }

    /** Uses up a once-only mark. */
    public void use(RuleMarkEntity mark) {
        used.add(mark);
    }

    /** Whether a rule's cooldown is still running. */
    public boolean cooling(RuleMarkEntity mark, long now) {
        return cooling.getOrDefault(mark, 0L) > now;
    }

    /** Starts a cooldown that ends at a game time. */
    public void cool(RuleMarkEntity mark, long until) {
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
    public Set<RuleMarkEntity> used() {
        return new LinkedHashSet<>(used);
    }

    /** A copy of the running cooldowns, for saving. */
    public Map<RuleMarkEntity, Long> coolingDown() {
        return new LinkedHashMap<>(cooling);
    }

    /** The reinforcement with an entity id. */
    public Optional<ReinforcementEntity> reinforcement(UUID id) {
        return Optional.ofNullable(brought.get(id));
    }

    /** Counts one against the limits, or updates what is known of it. */
    public void count(ReinforcementEntity reinforcement) {
        brought.put(reinforcement.id(), reinforcement);
    }

    /** Frees a reinforcement's place, and says whether there was one. */
    public boolean forget(UUID id) {
        return brought.remove(id) != null;
    }

    /**
     * Adds one whose place is reserved, running {@code add}, which says whether it was accepted and
     * whose exceptions pass through. Only a clean refusal frees the place: after an error the one
     * may be in the world, so it stays counted until it is seen to have vanished.
     */
    public boolean arrive(UUID id, BooleanSupplier add) {
        boolean accepted = add.getAsBoolean();
        if (!accepted) forget(id);
        return accepted;
    }

    /** Every reinforcement that holds a place. */
    public List<ReinforcementEntity> reinforcements() {
        return List.copyOf(brought.values());
    }

    /** How many reinforcements of one action hold a place. */
    public int countOf(String group) {
        return (int) brought.values().stream().filter(one -> one.group().equals(group)).count();
    }

    /** How many of this spawn action's may still be brought within both limits. */
    public int room(String group, int maxAlive, int landmarkLimit) {
        return Math.max(0, Math.min(maxAlive - countOf(group), landmarkLimit - brought.size()));
    }

    /** Returns a way to put everything back as it is now, for when what follows cannot be saved. */
    public Runnable restorePoint() {
        Map<UUID, Integer> standingsNow = new LinkedHashMap<>(standings);
        Set<RuleMarkEntity> usedNow = used();
        Map<RuleMarkEntity, Long> coolingNow = coolingDown();
        Map<UUID, ReinforcementEntity> broughtNow = new LinkedHashMap<>(brought);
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
