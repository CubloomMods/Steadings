package com.steadings.features.resident.integration;

import static com.steadings.core.constants.ResidentConstants.BRAIN_SPEED;
import static com.steadings.core.constants.ResidentConstants.FLEE_AWAY;
import static com.steadings.core.constants.ResidentConstants.FLEE_AWAY_HEIGHT;
import static com.steadings.core.constants.ResidentConstants.FLEE_NEAR;
import static com.steadings.core.constants.ResidentConstants.GOAL_SPEED;

import com.steadings.core.constants.Enums.GrudgeStance;
import com.steadings.features.resident.domain.Claim;
import com.steadings.features.resident.domain.Grudge;
import com.steadings.features.resident.domain.ResidentSlot;
import java.util.EnumSet;
import java.util.Optional;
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

    private final PathfinderMob mob;
    private final ResidentSlot slot;

    /**
     * The walk target this goal wrote last: a brain mob's other behaviours write the same memory.
     */
    private final Claim<WalkTarget> walking = new Claim<>();

    private Optional<Player> threat = Optional.empty();
    private Optional<Vec3> destination = Optional.empty();

    /** A goal that keeps the mob away from players its slot is to flee. */
    GrudgeFleeGoal(PathfinderMob mob, ResidentSlot slot) {
        this.mob = mob;
        this.slot = slot;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        threat = Optional.ofNullable(find());
        if (threat.isEmpty()) return false;
        destination = Optional.ofNullable(away());
        return destination.isPresent();
    }

    @Override
    public boolean canContinueToUse() {
        threat = Optional.ofNullable(find());
        return threat.isPresent();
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
        if (threat.filter(player -> mob.getTarget() == player).isPresent()) mob.setTarget(null);
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        if (destination.isEmpty()
                || mob.position().closerThan(destination.get(), 2)
                || !byBrain() && mob.getNavigation().isDone()) {
            destination = Optional.ofNullable(away());
        }
        walk();
    }

    @Override
    public void stop() {
        destination = Optional.empty();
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

    /** Keeps the mob walking to its escape point, by brain or by path finding. */
    private void walk() {
        if (destination.isEmpty()) return;
        Vec3 to = destination.get();
        if (byBrain()) {
            mob.getBrain()
                    .setMemory(
                            MemoryModuleType.WALK_TARGET,
                            walking.claim(new WalkTarget(to, BRAIN_SPEED, 0)));
        } else if (mob.getNavigation().isDone()) {
            mob.getNavigation().moveTo(to.x, to.y, to.z, GOAL_SPEED);
        }
    }

    private Vec3 away() {
        return DefaultRandomPos.getPosAway(
                mob, FLEE_AWAY, FLEE_AWAY_HEIGHT, threat.get().position());
    }

    /** The nearby player the slot is to flee, if there is one. */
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
                    && mob.distanceToSqr(player) <= FLEE_NEAR * FLEE_NEAR) {
                return player;
            }
        }
        return null;
    }
}
