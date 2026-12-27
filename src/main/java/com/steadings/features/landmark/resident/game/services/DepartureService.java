package com.steadings.features.landmark.resident.game.services;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;

/**
 * Takes a resident who has left out of the world: no death, so no drops, and whatever it carried
 * goes with it.
 */
public final class DepartureService {
    /** No instances: only static members. */
    private DepartureService() {}

    /**
     * Takes a resident out of the world with a puff of smoke. It is no death, so it drops nothing.
     */
    public static void remove(Entity entity) {
        release(entity);
        if (entity.level() instanceof ServerLevel level) {
            level.sendParticles(
                    ParticleTypes.POOF,
                    entity.getX(),
                    entity.getY() + entity.getBbHeight() / 2,
                    entity.getZ(),
                    20,
                    entity.getBbWidth() / 2,
                    entity.getBbHeight() / 4,
                    entity.getBbWidth() / 2,
                    0.02);
        }
        entity.discard();
    }

    /**
     * What Minecraft would free on a death and keeps on a discard: a lead, and a villager's bed,
     * job site and meeting point.
     */
    public static void release(Entity entity) {
        if (entity instanceof Mob mob && mob.isLeashed()) mob.dropLeash(true, true);
        if (entity instanceof Villager villager) {
            villager.releasePoi(MemoryModuleType.HOME);
            villager.releasePoi(MemoryModuleType.JOB_SITE);
            villager.releasePoi(MemoryModuleType.POTENTIAL_JOB_SITE);
            villager.releasePoi(MemoryModuleType.MEETING_POINT);
        }
    }
}
