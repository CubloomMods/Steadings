package com.steadings.reaction;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** What one generated landmark remembers for its reactions: standing, what has fired for good and what is cooling down. */
public final class LandmarkMemory {
    /** One rule, for one player or, without one, for the whole landmark. */
    public record Mark(String rule, Optional<UUID> player) {}

    private final Map<UUID, Integer> standings = new LinkedHashMap<>();
    private final Set<Mark> used = new LinkedHashSet<>();
    private final Map<Mark, Long> cooling = new LinkedHashMap<>();

    public int standing(UUID player) {
        return standings.getOrDefault(player, 0);
    }

    public void favor(UUID player, int amount) {
        setStanding(player, Standing.add(standing(player), amount));
    }

    /** Also how a saved standing comes back. */
    public void setStanding(UUID player, int standing) {
        if (standing == 0) standings.remove(player);
        else standings.put(player, standing);
    }

    public boolean used(Mark mark) {
        return used.contains(mark);
    }

    public void use(Mark mark) {
        used.add(mark);
    }

    public boolean cooling(Mark mark, long now) {
        return cooling.getOrDefault(mark, 0L) > now;
    }

    public void cool(Mark mark, long until) {
        cooling.put(mark, until);
    }

    /** Drops the cooldowns that have run out, so that they do not pile up in the save. */
    public void forgetCooled(long now) {
        cooling.values().removeIf(until -> until <= now);
    }

    public Map<UUID, Integer> standings() {
        return Map.copyOf(standings);
    }

    public Set<Mark> used() {
        return new LinkedHashSet<>(used);
    }

    public Map<Mark, Long> coolingDown() {
        return new LinkedHashMap<>(cooling);
    }

    /** @return puts everything back as it is now, for when what follows could not be saved */
    public Runnable restorePoint() {
        Map<UUID, Integer> standingsNow = new LinkedHashMap<>(standings);
        Set<Mark> usedNow = used();
        Map<Mark, Long> coolingNow = coolingDown();
        return () -> {
            standings.clear();
            standings.putAll(standingsNow);
            used.clear();
            used.addAll(usedNow);
            cooling.clear();
            cooling.putAll(coolingNow);
        };
    }
}
