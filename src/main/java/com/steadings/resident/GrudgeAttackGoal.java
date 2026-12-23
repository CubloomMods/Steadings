package com.steadings.resident;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/**
 * Keeps a mob's target on a player its slot holds a grudge against. It only names the target: whether and how the mob attacks is its own
 * AI's business. Set again every tick, because a mob's own goals and memories would let it go.
 */
final class GrudgeAttackGoal extends Goal {
    private static final double LEAST_RANGE = 16;

    private final Mob mob;
    private final ResidentSlot slot;
    private Player target;
    /** The home area while it is lifted for a chase. */
    private BlockPos home;
    private float homeRadius;

    GrudgeAttackGoal(Mob mob, ResidentSlot slot) {
        this.mob = mob;
        this.slot = slot;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        target = find();
        return target != null;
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
        if (target == null) return;
        Grudge grudge = slot.grudge(target.getUUID()).orElse(null);
        if (grudge == null) return;
        if (grudge.ignoreHome() && mob.hasRestriction()) {
            home = mob.getRestrictCenter();
            homeRadius = mob.getRestrictRadius();
            mob.clearRestriction();
        } else if (!grudge.ignoreHome()) {
            restoreHome();
        }
        if (mob.getTarget() != target) mob.setTarget(target);
        // For the mobs that read their target from memory; ignored by the others.
        mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, (LivingEntity) target);
    }

    @Override
    public void stop() {
        restoreHome();
        // Only what this goal set: the mob may have found something of its own to fight.
        if (mob.getTarget() instanceof Player player && slot.grudge(player.getUUID()).isPresent()) {
            mob.setTarget(null);
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    private void restoreHome() {
        if (home == null) return;
        mob.restrictTo(home, (int) homeRadius);
        home = null;
    }

    /** The nearest one it may go after: online, in this world, not creative, within its follow range and, unless allowed, its home. */
    private Player find() {
        if (slot.grudges().isEmpty() || !slot.occupant().filter(mob.getUUID()::equals).isPresent()) return null;
        long now = mob.getServer().overworld().getGameTime();
        double range = mob.getAttributes().hasAttribute(Attributes.FOLLOW_RANGE)
                ? Math.max(LEAST_RANGE, mob.getAttributeValue(Attributes.FOLLOW_RANGE)) : LEAST_RANGE;
        Player nearest = null;
        double best = range * range;
        for (Grudge grudge : slot.grudges()) {
            if (grudge.stance() != Grudge.Stance.ATTACK || !grudge.active(now)) continue;
            Player player = mob.level().getPlayerByUUID(grudge.player());
            if (player == null || !mob.canAttack(player) || mob.distanceToSqr(player) > best) continue;
            // A lifted home area does not count against anyone.
            boolean outside = home != null ? !home.closerThan(player.blockPosition(), homeRadius)
                    : mob.hasRestriction() && !mob.isWithinRestriction(player.blockPosition());
            if (outside && !grudge.ignoreHome()) continue;
            nearest = player;
            best = mob.distanceToSqr(player);
        }
        return nearest;
    }
}
