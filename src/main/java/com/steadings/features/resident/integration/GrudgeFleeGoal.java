package com.steadings.features.resident.integration;

import com.steadings.core.constants.GrudgeStance;
import com.steadings.features.resident.domain.Claim;
import com.steadings.features.resident.domain.Grudge;
import com.steadings.features.resident.domain.ResidentSlot;
import java.util.EnumSet;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Walks a mob away from a nearby player its slot is to flee, with Minecraft's own path finding. A
 * mob that moves by memory gets a walk target instead, or its brain would steer it back.
 */
final class GrudgeFleeGoal extends Goal {
    private static final double NEAR = 16;
    private static final int AWAY = 16;
    private static final int AWAY_HEIGHT = 7;
    private static final double GOAL_SPEED = 1.25;
    private static final float BRAIN_SPEED = 0.75F;

    private final PathfinderMob mob;
    private final ResidentSlot slot;

    /**
     * The walk target this goal wrote last: a brain mob's other behaviours write the same memory.
     */
    private final Claim<WalkTarget> walking = new Claim<>();

    private Player threat;
    private Vec3 destination;

    GrudgeFleeGoal(PathfinderMob mob, ResidentSlot slot) {
        this.mob = mob;
        this.slot = slot;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        threat = find();
        if (threat == null) return false;
        destination = away();
        return destination != null;
    }

    @Override
    public boolean canContinueToUse() {
        threat = find();
        return threat != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        walk();
    }

    @Override
    public void tick() {
        if (mob.getTarget() == threat) mob.setTarget(null);
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        if (destination == null
                || mob.position().closerThan(destination, 2)
                || !byBrain() && mob.getNavigation().isDone()) {
            destination = away();
        }
        walk();
    }

    @Override
    public void stop() {
        destination = null;
        if (!byBrain()) {
            mob.getNavigation().stop();
        } else if (walking.release(mob.getBrain().getMemory(MemoryModuleType.WALK_TARGET))) {
            // Only then: stopping the path under another behaviour's target would make the brain
            // drop that target too.
            mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            mob.getNavigation().stop();
        }
    }

    private boolean byBrain() {
        return mob.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED);
    }

    private void walk() {
        if (destination == null) return;
        if (byBrain()) {
            mob.getBrain()
                    .setMemory(
                            MemoryModuleType.WALK_TARGET,
                            walking.claim(new WalkTarget(destination, BRAIN_SPEED, 0)));
        } else if (mob.getNavigation().isDone()) {
            mob.getNavigation().moveTo(destination.x, destination.y, destination.z, GOAL_SPEED);
        }
    }

    private Vec3 away() {
        return DefaultRandomPos.getPosAway(mob, AWAY, AWAY_HEIGHT, threat.position());
    }

    private Player find() {
        if (slot.grudges().isEmpty() || !slot.occupant().filter(mob.getUUID()::equals).isPresent())
            return null;
        long now = mob.getServer().overworld().getGameTime();
        for (Grudge grudge : slot.grudges()) {
            if (grudge.stance() != GrudgeStance.FLEE || !grudge.active(now)) continue;
            Player player = mob.level().getPlayerByUUID(grudge.player());
            if (player != null
                    && player.isAlive()
                    && !player.isCreative()
                    && !player.isSpectator()
                    && mob.distanceToSqr(player) <= NEAR * NEAR) {
                return player;
            }
        }
        return null;
    }
}
