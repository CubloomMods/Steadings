package com.steadings.features.landmark.game.handlers;

import com.steadings.features.landmark.data.repositories.SavedLandmarkRepository;
import com.steadings.shared.game.mappers.PointMapper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;

/**
 * Refuses monsters that would spawn by nature around a landmark that asked for it. What spawners,
 * commands, eggs and reactions bring is left alone, and so is what walks in.
 */
public final class MonsterSpawnHandler {
    /** No instances: only static members. */
    private MonsterSpawnHandler() {}

    /** Refuses the spawn when a standing landmark guards the place. */
    public static void positionCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL) return;
        Mob mob = event.getEntity();
        // Other mods' monsters may only say it one of the two ways.
        if (!(mob instanceof Enemy) && mob.getType().getCategory() != MobCategory.MONSTER) return;
        ServerLevel level = event.getLevel().getLevel();
        if (SavedLandmarkRepository.of(level)
                .index()
                .guardedAt(PointMapper.point(mob.blockPosition()))) {
            event.setResult(Event.Result.DENY);
        }
    }
}
