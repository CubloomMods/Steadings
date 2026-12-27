package com.steadings.features.landmark.resident.game.goals;

import static com.steadings.core.constants.Constants.Resident.FOREVER;
import static com.steadings.core.constants.Constants.Resident.GRUDGE_PRIORITY;
import static com.steadings.core.constants.Constants.Resident.LEAST_RANGE;

import com.steadings.core.constants.Enums.GrudgeStance;
import com.steadings.features.resident.domain.entities.GrudgeEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;

/**
 * Keeps a mob's target on a player its slot holds a grudge against. It only names the target:
 * whether and how the mob attacks is its own AI's business. Set again every tick, because a mob's
 * own goals and memories would let it go.
 */
public final class GrudgeAttackGoal extends Goal {

    /** The resident that may attack. */
    private final Mob mob;

    /** The grudges of its slot. */
    private final Supplier<List<GrudgeEntity>> grudges;

    /** Whether its policy lets it act now. */
    private final BooleanSupplier mayAct;

    /** The player being chased now. */
    private Optional<Player> target = Optional.empty();

    /** The home area while it is lifted for a chase. */
    private Optional<BlockPos> home = Optional.empty();

    /** The radius of the lifted home area. */
    private float homeRadius;

    /** Blocks a chase covers at least. */
    private final double leastRange;

    /** A goal that targets the players the grudges name. */
    private GrudgeAttackGoal(
            Mob mob,
            Supplier<List<GrudgeEntity>> grudges,
            BooleanSupplier mayAct,
            double leastRange) {
        this.leastRange = leastRange;
        this.mob = mob;
        this.grudges = grudges;
        this.mayAct = mayAct;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    /** For a resident: what its slot holds, while it is the one standing in it. */
    public static GrudgeAttackGoal of(Mob mob, ResidentSlotEntity slot) {
        return new GrudgeAttackGoal(
                mob,
                slot::grudges,
                () -> slot.occupant().filter(mob.getUUID()::equals).isPresent(),
                slot.resident().policy().manner().chaseRange());
    }

    /** Sends a mob that is no resident after a player, for as long as it lives. Safe to repeat. */
    public static void hunt(Mob mob, UUID player) {
        if (mob.targetSelector.getAvailableGoals().stream()
                .anyMatch(goal -> goal.getGoal() instanceof GrudgeAttackGoal)) return;
        List<GrudgeEntity> grudge =
                List.of(new GrudgeEntity(player, GrudgeStance.ATTACK, FOREVER, false));
        mob.targetSelector.addGoal(
                GRUDGE_PRIORITY, new GrudgeAttackGoal(mob, () -> grudge, () -> true, LEAST_RANGE));
    }

    /** The attack grudge against a player, if any. */
    private Optional<GrudgeEntity> grudge(Player player) {
        return grudges.get().stream()
                .filter(grudge -> grudge.player().equals(player.getUUID()))
                .findFirst();
    }

    @Override
    public boolean canUse() {
        target = find();
        return target.isPresent();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        tick();
    }

    @Override
    public void tick() {
        if (target.isEmpty()) return;
        Player player = target.get();
        GrudgeEntity grudge = grudge(player).orElse(null);
        if (grudge == null) return;
        if (grudge.ignoreHome() && mob.hasRestriction()) {
            home = Optional.of(mob.getRestrictCenter());
            homeRadius = mob.getRestrictRadius();
            mob.clearRestriction();
        } else if (!grudge.ignoreHome()) {
            restoreHome();
        }
        if (mob.getTarget() != player) mob.setTarget(player);
        // For the mobs that read their target from memory; ignored by the others.
        mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, (LivingEntity) player);
    }

    @Override
    public void stop() {
        restoreHome();
        // Only what this goal set: the mob may have found something of its own to fight.
        if (mob.getTarget() instanceof Player player && grudge(player).isPresent()) {
            mob.setTarget(null);
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    /** Gives back the home radius that a chase lifted. */
    private void restoreHome() {
        if (home.isEmpty()) return;
        mob.restrictTo(home.get(), (int) homeRadius);
        home = Optional.empty();
    }

    /**
     * The nearest one it may go after: online, in this world, not creative, within its follow range
     * and, unless allowed, its home.
     */
    private Optional<Player> find() {
        List<GrudgeEntity> held = grudges.get();
        if (held.isEmpty() || !mayAct.getAsBoolean()) return Optional.empty();
        long now = mob.getServer().overworld().getGameTime();
        double range =
                mob.getAttributes().hasAttribute(Attributes.FOLLOW_RANGE)
                        ? Math.max(leastRange, mob.getAttributeValue(Attributes.FOLLOW_RANGE))
                        : leastRange;
        Player nearest = null;
        double best = range * range;
        for (GrudgeEntity grudge : held) {
            if (grudge.stance() != GrudgeStance.ATTACK || !grudge.active(now)) continue;
            Player player = mob.level().getPlayerByUUID(grudge.player());
            if (player == null || !mob.canAttack(player) || mob.distanceToSqr(player) > best)
                continue;
            // A lifted home area does not count against anyone.
            boolean outside =
                    home.isPresent()
                            ? !home.get().closerThan(player.blockPosition(), homeRadius)
                            : mob.hasRestriction()
                                    && !mob.isWithinRestriction(player.blockPosition());
            if (outside && !grudge.ignoreHome()) continue;
            nearest = player;
            best = mob.distanceToSqr(player);
        }
        return Optional.ofNullable(nearest);
    }
}
