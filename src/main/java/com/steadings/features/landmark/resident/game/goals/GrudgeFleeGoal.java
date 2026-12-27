package com.steadings.features.landmark.resident.game.goals;

import static com.steadings.core.constants.Constants.Resident.BRAIN_SPEED;
import static com.steadings.core.constants.Constants.Resident.FLEE_AWAY_HEIGHT;
import static com.steadings.core.constants.Constants.Resident.FLEE_PICK_TICKS;
import static com.steadings.core.constants.Constants.Resident.FLEE_STUCK_DISTANCE;
import static com.steadings.core.constants.Constants.Resident.FLEE_STUCK_TICKS;
import static com.steadings.core.constants.Constants.Resident.FLEE_TRIES;
import static com.steadings.core.constants.Constants.Resident.GOAL_SPEED;

import com.steadings.core.constants.Enums.GrudgeStance;
import com.steadings.features.resident.domain.entities.GrudgeEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.features.resident.domain.states.ClaimState;
import com.steadings.features.resident.domain.states.ProgressState;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Walks a mob away from a player its slot is to flee. It heads for where a path really ends and
 * picks again when it stops getting anywhere, so a wall does not hold it. A mob that moves by
 * memory gets a walk target, or its brain would steer it back.
 */
public final class GrudgeFleeGoal extends Goal {

    /** The resident that may flee. */
    private final PathfinderMob mob;

    /** Its slot. */
    private final ResidentSlotEntity slot;

    /**
     * The walk target this goal wrote last: a brain mob's other behaviours write the same memory.
     */
    private final ClaimState<WalkTarget> walking = new ClaimState<>();

    /** Notices that it stopped getting anywhere. */
    private final ProgressState progress = new ProgressState(FLEE_STUCK_TICKS, FLEE_STUCK_DISTANCE);

    /** The mob's age in ticks when it last chose where to go. */
    private int picked;

    /** The player being fled. */
    private Optional<Player> threat = Optional.empty();

    /** Where it is heading. */
    private Optional<Vec3> destination = Optional.empty();

    /** A goal that keeps the mob away from players its slot is to flee. */
    public GrudgeFleeGoal(PathfinderMob mob, ResidentSlotEntity slot) {
        this.mob = mob;
        this.slot = slot;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        threat = find();
        if (threat.isEmpty()) return false;
        pick();
        return destination.isPresent();
    }

    @Override
    public boolean canContinueToUse() {
        threat = find();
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
        // Asked every tick, so that it times each destination from the start.
        boolean stuck = progress.stuck(mob.getX(), mob.getY(), mob.getZ());
        boolean over =
                destination.isEmpty()
                        || mob.position().closerThan(destination.get(), 2)
                        || !byBrain() && mob.getNavigation().isDone();
        if (stuck || over && mob.tickCount - picked >= FLEE_PICK_TICKS) {
            if (stuck) mob.getNavigation().stop();
            pick();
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

    /** Whether its brain steers it by walk targets. */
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
                            walking.claim(new WalkTarget(to, (float) (BRAIN_SPEED * speed()), 0)));
        } else if (mob.getNavigation().isDone()) {
            mob.getNavigation().moveTo(to.x, to.y, to.z, GOAL_SPEED * speed());
        }
    }

    /** Chooses the next place to flee to. */
    private void pick() {
        // The last destination stays when none is found: there is no path to work out in mid-air.
        away().ifPresent(next -> destination = Optional.of(next));
        picked = mob.tickCount;
        progress.reset();
    }

    /**
     * Where the path that gets furthest from the threat ends, out of a few tries. A place behind a
     * wall counts only as far as the path to it goes.
     */
    private Optional<Vec3> away() {
        Vec3 from = threat.get().position();
        Vec3 best = null;
        for (int i = 0; i < FLEE_TRIES; i++) {
            Vec3 wanted =
                    DefaultRandomPos.getPosAway(
                            mob,
                            slot.resident().policy().manner().fleeAway(),
                            FLEE_AWAY_HEIGHT,
                            from);
            if (wanted == null) continue;
            Path path = mob.getNavigation().createPath(BlockPos.containing(wanted), 0);
            if (path == null || path.getEndNode() == null) continue;
            Vec3 end = Vec3.atBottomCenterOf(path.getEndNode().asBlockPos());
            if (best == null || end.distanceToSqr(from) > best.distanceToSqr(from)) best = end;
        }
        // The navigation remembers the last place asked about and rebuilds its path to it when a
        // block changes, so the last one asked about has to be the one chosen.
        if (best != null) mob.getNavigation().createPath(BlockPos.containing(best), 0);
        return Optional.ofNullable(best);
    }

    /** How fast this resident flees, compared with the usual. */
    private double speed() {
        return slot.resident().policy().manner().fleeSpeed();
    }

    /** The nearby player the slot is to flee, if there is one. */
    private Optional<Player> find() {
        if (slot.grudges().isEmpty() || !slot.occupant().filter(mob.getUUID()::equals).isPresent())
            return Optional.empty();
        long now = mob.getServer().overworld().getGameTime();
        double near = slot.resident().policy().manner().fleeNear();
        for (GrudgeEntity grudge : slot.grudges()) {
            if (grudge.stance() != GrudgeStance.FLEE || !grudge.active(now)) continue;
            Player player = mob.level().getPlayerByUUID(grudge.player());
            if (player != null
                    && player.isAlive()
                    && !player.isCreative()
                    && !player.isSpectator()
                    && mob.distanceToSqr(player) <= near * near) {
                return Optional.of(player);
            }
        }
        return Optional.empty();
    }
}
