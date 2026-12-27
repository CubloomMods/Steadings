package com.steadings.features.landmark.resident.game.handlers;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Resident.GRUDGE_PRIORITY;
import static com.steadings.core.constants.Constants.Resident.HOME_GOAL_PRIORITY;

import com.steadings.core.constants.Enums.CombatMode;
import com.steadings.core.constants.Enums.GrudgeStance;
import com.steadings.core.constants.Enums.Protection;
import com.steadings.features.landmark.resident.game.dtos.SlotRefDto;
import com.steadings.features.landmark.resident.game.goals.GrudgeAttackGoal;
import com.steadings.features.landmark.resident.game.goals.GrudgeFleeGoal;
import com.steadings.features.landmark.resident.game.services.DepartureService;
import com.steadings.features.resident.domain.entities.GrudgeEntity;
import com.steadings.features.resident.domain.entities.ResidentEntity;
import com.steadings.features.resident.domain.entities.ResidentPolicyEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.shared.game.mappers.PointMapper;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Applies a resident's policy to the one who holds its slot, and to nobody else. What the game
 * forgets on a reload (the home area) is set up again when the resident joins a level; the rest
 * answers events. Nothing ticks.
 */
public final class ResidentPolicyHandler {

    /** The slot an entity holds, if it is a resident. */
    private final Function<Entity, Optional<SlotRefDto>> held;

    /** Applies the policy of whichever slot {@code held} says an entity holds. */
    ResidentPolicyHandler(Function<Entity, Optional<SlotRefDto>> held) {
        this.held = held;
    }

    /** Listens for what a resident's policy changes. */
    void register(IEventBus bus) {
        bus.addListener(this::joined);
        // Last, so that no other mod puts a target back afterwards.
        bus.addListener(EventPriority.LOWEST, this::targeting);
        bus.addListener(this::damaged);
        bus.addListener(this::dropping);
        bus.addListener(this::droppingExperience);
    }

    /**
     * One-time setup, safe to repeat. The home area only applies in the dimension of its landmark.
     */
    public static void setUp(Entity entity, SlotRefDto ref) {
        try {
            configure(entity, ref);
        } catch (RuntimeException broken) {
            // Another mod's mob must not stop the server.
            LOG.error(
                    "Resident slot '{}': could not apply its settings to '{}'",
                    ref.slot().name(),
                    ref.slot().resident().entity(),
                    broken);
        }
    }

    /**
     * Applies the policy and the grudge goals to a mob; anything that is not a mob is left alone.
     */
    private static void configure(Entity entity, SlotRefDto ref) {
        if (!(entity instanceof Mob mob)) return;
        ResidentSlotEntity slot = ref.slot();
        ResourceKey<Level> home = ref.dimension();
        // Only where reactions can ask for it: a landmark without them leaves every mob's AI as it
        // was.
        if (!ref.record().reactions().isEmpty()) listen(mob, slot);
        ResidentPolicyEntity policy = slot.resident().policy();
        if (policy.combat() == CombatMode.PASSIVE) {
            mob.setTarget(null);
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
        if (policy.homeRadius().isEmpty() || !mob.level().dimension().equals(home)) return;
        mob.restrictTo(PointMapper.blockPos(slot.position()), policy.homeRadius().get());
        // Vanilla's own way back home, for the mobs that walk with goals and do not have it
        // already.
        if (mob instanceof PathfinderMob walker
                && walker.goalSelector.getAvailableGoals().stream()
                        .noneMatch(goal -> goal.getGoal() instanceof MoveTowardsRestrictionGoal)) {
            walker.goalSelector.addGoal(
                    HOME_GOAL_PRIORITY,
                    new MoveTowardsRestrictionGoal(walker, policy.manner().homeSpeed()));
        }
    }

    /** Adds the goals that act on grudges, once. */
    private static void listen(Mob mob, ResidentSlotEntity slot) {
        if (mob.targetSelector.getAvailableGoals().stream()
                .noneMatch(goal -> goal.getGoal() instanceof GrudgeAttackGoal)) {
            mob.targetSelector.addGoal(GRUDGE_PRIORITY, GrudgeAttackGoal.of(mob, slot));
        }
        if (mob instanceof PathfinderMob walker
                && walker.goalSelector.getAvailableGoals().stream()
                        .noneMatch(goal -> goal.getGoal() instanceof GrudgeFleeGoal)) {
            walker.goalSelector.addGoal(GRUDGE_PRIORITY, new GrudgeFleeGoal(walker, slot));
        }
    }

    /** Says once, at spawn, what a policy cannot do for this entity. */
    public static void warnUnsupported(Entity entity, ResidentSlotEntity slot) {
        ResidentPolicyEntity policy = slot.resident().policy();
        if (!(entity instanceof Mob)
                && (policy.combat() != CombatMode.NATIVE || policy.homeRadius().isPresent())) {
            LOG.warn(
                    "Resident slot '{}': '{}' is not a mob, so \"combat\" and \"homeRadius\" do nothing",
                    slot.name(),
                    slot.resident().entity());
        } else if (!(entity instanceof PathfinderMob) && policy.homeRadius().isPresent()) {
            LOG.warn(
                    "Resident slot '{}': '{}' has no walking AI that \"homeRadius\" can bring home",
                    slot.name(),
                    slot.resident().entity());
        }
        if (!(entity instanceof LivingEntity)
                && (!policy.protectFrom().isEmpty() || !policy.dropLoot())) {
            LOG.warn(
                    "Resident slot '{}': '{}' is not a living entity, so \"protectFrom\" and \"dropLoot\" do nothing",
                    slot.name(),
                    slot.resident().entity());
        }
    }

    /** Sets up a resident that joins a world, or removes one that has left for good. */
    private void joined(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel)) return;
        held.apply(event.getEntity())
                .ifPresent(ref -> {
                    if (!ref.slot().departed()) {
                        setUp(event.getEntity(), ref);
                        return;
                    }
                    // It was not loaded when it was made to leave.
                    DepartureService.release(event.getEntity());
                    event.setCanceled(true);
                });
    }

    /** Refuses or forces a target according to the resident's combat mode and grudges. */
    private void targeting(LivingChangeTargetEvent event) {
        LivingEntity candidate = event.getNewAboutToBeSetTarget();
        if (candidate == null || !(event.getEntity() instanceof Mob mob)) return;
        held.apply(mob)
                .ifPresent(holder -> {
                    Optional<GrudgeEntity> grudge =
                            holder.slot()
                                    .grudge(candidate.getUUID())
                                    .filter(kept ->
                                            kept.active(mob.getServer().overworld().getGameTime()));
                    if (grudge.isPresent()) {
                        // A reaction is more specific than "combat": it may be attacked, and one
                        // who is fled is left alone.
                        if (grudge.get().stance() == GrudgeStance.FLEE)
                            event.setNewAboutToBeSetTarget(null);
                        return;
                    }
                    CombatMode mode = holder.slot().resident().policy().combat();
                    if (mode.mayTarget(
                            candidate == mob.getTarget(), candidate == mob.getLastHurtByMob()))
                        return;
                    // Cancelling would keep an earlier target, which a passive resident must not
                    // have.
                    if (mode == CombatMode.PASSIVE) event.setNewAboutToBeSetTarget(null);
                    else event.setCanceled(true);
                });
    }

    /** Stops damage the resident is protected from. */
    private void damaged(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        // The void, /kill and creative players stay able to remove anyone.
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.isCreativePlayer()) return;
        LivingEntity entity = event.getEntity();
        held.apply(entity)
                .ifPresent(holder -> {
                    ResidentEntity resident = holder.slot().resident();
                    // Only while it is what the creator configured: a zombie villager must not stay
                    // unharmable.
                    if (!BuiltInRegistries.ENTITY_TYPE
                            .getKey(entity.getType())
                            .toString()
                            .equals(resident.entity())) return;
                    Entity by = source.getEntity();
                    Protection.against(
                                    by instanceof Player,
                                    by instanceof Enemy,
                                    by instanceof LivingEntity)
                            .filter(resident.policy().protectFrom()::contains)
                            .ifPresent(protection -> event.setCanceled(true));
                });
    }

    /** Drops no items when the policy says so. */
    private void dropping(LivingDropsEvent event) {
        if (dropsNothing(event.getEntity())) event.setCanceled(true);
    }

    /** Drops no experience when the policy says so. */
    private void droppingExperience(LivingExperienceDropEvent event) {
        if (dropsNothing(event.getEntity())) event.setCanceled(true);
    }

    /** Whether the landmark says this resident drops nothing. */
    private boolean dropsNothing(Entity entity) {
        return held.apply(entity)
                .filter(holder -> !holder.slot().resident().policy().dropLoot())
                .isPresent();
    }
}
