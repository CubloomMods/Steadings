package com.steadings.features.world.integration;

import static com.steadings.core.constants.ModConstants.TICKS_PER_SECOND;
import static com.steadings.core.constants.ReactionConstants.COMMAND_PERMISSION;
import static com.steadings.core.constants.ResidentConstants.FOREVER;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.steadings.Steadings;
import com.steadings.core.constants.Enums.GrudgeStance;
import com.steadings.features.instance.LandmarkRecord;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.reaction.domain.Action;
import com.steadings.features.reaction.domain.CommandText;
import com.steadings.features.reaction.domain.SpawnOrder;
import com.steadings.features.reaction.domain.Step;
import com.steadings.features.reaction.domain.Targets;
import com.steadings.features.reaction.domain.Trigger;
import com.steadings.features.reaction.usecases.ReactionStage;
import com.steadings.features.reaction.usecases.RunReactionsParams;
import com.steadings.features.reaction.usecases.RunReactionsUseCase;
import com.steadings.features.resident.domain.Grudge;
import com.steadings.features.resident.domain.ResidentSlot;
import com.steadings.features.world.domain.LandmarkEvent;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.phys.Vec3;

/** Carries out a landmark's reactions to an event. Server thread only; loads no chunk. */
public final class ReactionRunner {
    private final RunReactionsUseCase runReactions = new RunReactionsUseCase();

    /** The places reinforcements are tried at, kept between events. */
    private final SpawnOrder spawnOrder = new SpawnOrder();

    /** Runs the rules of the landmark an event belongs to. Server thread only. */
    public void react(MinecraftServer server, LandmarkEvent event) {
        ServerLevel level =
                server.getLevel(
                        ResourceKey.create(
                                Registries.DIMENSION, ResourceLocation.parse(event.dimension())));
        if (level == null) return;
        LandmarkSavedData data = LandmarkSavedData.of(level);
        data.index()
                .get(event.type(), event.startChunk())
                .filter(record -> !record.reactions().isEmpty())
                .ifPresent(record -> {
                    Scene scene = new Scene(server, level, data, record, event, spawnOrder);
                    runReactions.execute(
                            new RunReactionsParams(
                                    record.reactions(),
                                    record.memory(),
                                    scene.trigger(),
                                    scene,
                                    (action, failed) ->
                                            Steadings.LOG.error(
                                                    "Landmark '{}': {} failed",
                                                    record.type(),
                                                    action,
                                                    failed)));
                });
    }

    /** One event at one landmark. */
    private static final class Scene implements ReactionStage {
        private final MinecraftServer server;
        private final ServerLevel level;
        private final LandmarkSavedData data;
        private final LandmarkRecord record;
        private final LandmarkEvent event;
        private final Optional<ServerPlayer> player;

        private final ReinforcementSpawn reinforcements;

        private Scene(
                MinecraftServer server,
                ServerLevel level,
                LandmarkSavedData data,
                LandmarkRecord record,
                LandmarkEvent event,
                SpawnOrder spawnOrder) {
            this.server = server;
            this.level = level;
            this.data = data;
            this.record = record;
            this.event = event;
            this.player = event.player().map(uuid -> server.getPlayerList().getPlayer(uuid));
            this.reinforcements =
                    new ReinforcementSpawn(server, level, data, record, event, spawnOrder);
        }

        private Trigger trigger() {
            return new Trigger(
                    event.kind(),
                    event.resident().map(LandmarkEvent.ResidentRef::slot),
                    event.player(),
                    player.map(online -> online.getGameProfile().getName())
                            .filter(CommandText::safeName),
                    event.afterDestruction(),
                    server.overworld().getGameTime());
        }

        @Override
        public Optional<Step> prepare(String place, Action action) {
            if (action instanceof Action.Spawn spawn) return reinforcements.prepare(place, spawn);
            if (action instanceof Action.Say say) return say(say);
            if (action instanceof Action.Command command) return Optional.of(command(command));
            if (action instanceof Action.Leave leave) return leave(leave);
            if (action instanceof Action.Attack attack) {
                return grudge(
                        attack.who(), GrudgeStance.ATTACK, attack.seconds(), attack.ignoreHome());
            }
            if (action instanceof Action.Flee flee)
                return grudge(flee.who(), GrudgeStance.FLEE, flee.seconds(), false);
            return Optional.empty();
        }

        @Override
        public Runnable restorePoint() {
            List<Runnable> slots = record.slots().stream().map(ResidentSlot::restorePoint).toList();
            return () -> slots.forEach(Runnable::run);
        }

        @Override
        public void changed() {
            data.setDirty();
        }

        @Override
        public boolean save() {
            boolean saved = data.commit(level);
            if (!saved) {
                Steadings.LOG.error(
                        "Landmark '{}': its state could not be saved, so its reactions to this {} do not run",
                        record.type(),
                        event.kind());
            }
            return saved;
        }

        /**
         * Said to the responsible player, if they are online and the one named as saying it is
         * around.
         */
        private Optional<Step> say(Action.Say say) {
            if (player.isEmpty()) return Optional.empty();
            ServerPlayer to = player.get();
            String text =
                    CommandText.fill(say.text(), Map.of("player", to.getGameProfile().getName()));
            Component message = Component.literal(text);
            if (say.speaker().isPresent()) {
                Optional<Entity> speaker = living(say.speaker().get());
                if (speaker.isEmpty()) return Optional.empty();
                message =
                        Component.literal("<")
                                .append(speaker.get().getDisplayName())
                                .append("> ")
                                .append(message);
            }
            Component said = message;
            return Optional.of(new Step(Step.NOTHING, () -> to.sendSystemMessage(said), false));
        }

        /**
         * The slots close now; whoever is loaded goes now, the others when they are next loaded.
         */
        private Optional<Step> leave(Action.Leave leave) {
            List<ResidentSlot> chosen =
                    chosen(leave.who()).stream().filter(ResidentSlot::open).toList();
            if (chosen.isEmpty()) return Optional.empty();
            // Found before the slots close, while they still count as standing in them.
            List<Entity> there =
                    chosen.stream().map(this::loaded).flatMap(Optional::stream).toList();
            return Optional.of(
                    new Step(
                            () -> chosen.forEach(ResidentSlot::depart),
                            () -> there.forEach(Departure::remove),
                            true));
        }

        /**
         * Kept by the slot, where the residents' own goals read it, now or when they are next
         * loaded.
         */
        private Optional<Step> grudge(
                Targets who, GrudgeStance stance, Optional<Integer> seconds, boolean ignoreHome) {
            List<ResidentSlot> chosen = chosen(who).stream().filter(ResidentSlot::open).toList();
            if (event.player().isEmpty() || chosen.isEmpty()) return Optional.empty();
            long now = server.overworld().getGameTime();
            Grudge grudge =
                    new Grudge(
                            event.player().get(),
                            stance,
                            seconds.map(time -> now + time * TICKS_PER_SECOND).orElse(FOREVER),
                            ignoreHome);
            return Optional.of(
                    new Step(
                            () ->
                                    chosen.forEach(slot -> {
                                        slot.forgetPastGrudges(now);
                                        slot.hold(grudge);
                                    }),
                            () -> chosen.forEach(slot -> warnIfUnable(slot, stance)),
                            false));
        }

        /** The slots an action names, in the landmark's order. */
        private List<ResidentSlot> chosen(Targets who) {
            Optional<LandmarkEvent.ResidentRef> self = event.resident();
            return record.slots().stream()
                    .filter(slot ->
                            who.all()
                                    || who.slots().contains(slot.name())
                                    || who.self()
                                            && self.filter(ref ->
                                                            ref.slot().equals(slot.name())
                                                                    && ref.position()
                                                                            .equals(
                                                                                    slot
                                                                                            .position()))
                                                    .isPresent())
                    .toList();
        }

        /** Warns when the resident's mob cannot do what it was told. */
        private void warnIfUnable(ResidentSlot slot, GrudgeStance stance) {
            loaded(slot)
                    .ifPresent(entity -> {
                        boolean unable =
                                stance == GrudgeStance.FLEE
                                        ? !(entity instanceof PathfinderMob)
                                        : !(entity instanceof Mob mob)
                                                || !mob.getAttributes()
                                                                .hasAttribute(
                                                                        Attributes.ATTACK_DAMAGE)
                                                        && !(mob instanceof RangedAttackMob);
                        if (unable) {
                            Steadings.LOG.warn(
                                    "Landmark '{}', slot '{}': '{}' cannot {}",
                                    record.type(),
                                    slot.name(),
                                    slot.resident().entity(),
                                    stance == GrudgeStance.FLEE
                                            ? "flee"
                                            : "attack, so it may do nothing");
                        }
                    });
        }

        /** The one standing in a slot, if alive and loaded, in whatever dimension it has got to. */
        private Optional<Entity> loaded(ResidentSlot slot) {
            if (!slot.alive()) return Optional.empty();
            for (ServerLevel where : server.getAllLevels()) {
                Entity entity = slot.occupant().map(where::getEntity).orElse(null);
                if (entity != null && entity.isAlive()) return Optional.of(entity);
            }
            return Optional.empty();
        }

        /** A loaded, living resident of a slot name. */
        private Optional<Entity> living(String slot) {
            return record.slots().stream()
                    .filter(candidate -> candidate.name().equals(slot))
                    .map(this::loaded)
                    .flatMap(Optional::stream)
                    .findFirst();
        }

        /**
         * The server is the sender, with no entity: a command cannot borrow the player's
         * permissions, not even those a mod keeps per player. It names the player through
         * placeholders.
         */
        private Step command(Action.Command command) {
            BlockPos at = LandmarkSavedData.blockPos(record.position());
            String text =
                    CommandText.fill(
                            command.command(),
                            Map.of(
                                    "player",
                                    player.map(online -> online.getGameProfile().getName())
                                            .orElse(""),
                                    "uuid",
                                    event.player().map(Object::toString).orElse(""),
                                    "x",
                                    Integer.toString(at.getX()),
                                    "y",
                                    Integer.toString(at.getY()),
                                    "z",
                                    Integer.toString(at.getZ()),
                                    "dimension",
                                    event.dimension()));
            return new Step(
                    Step.NOTHING,
                    () -> execute(at, text.startsWith("/") ? text.substring(1) : text),
                    true);
        }

        /** Runs one server command at the landmark, and logs a failure. */
        private void execute(BlockPos at, String command) {
            CommandSourceStack source =
                    server.createCommandSourceStack()
                            .withLevel(level)
                            .withPosition(Vec3.atBottomCenterOf(at))
                            .withPermission(COMMAND_PERMISSION)
                            .withSuppressedOutput()
                            .withCallback((success, result) -> {
                                if (!success)
                                    Steadings.LOG.warn(
                                            "Landmark '{}': the command '{}' failed",
                                            record.type(),
                                            command);
                            });
            // Output is suppressed, so a command that cannot even be read would otherwise vanish
            // without a word.
            ParseResults<CommandSourceStack> parsed =
                    server.getCommands().getDispatcher().parse(command, source);
            CommandSyntaxException unreadable = Commands.getParseException(parsed);
            if (unreadable != null) {
                Steadings.LOG.warn(
                        "Landmark '{}': the command '{}' cannot run: {}",
                        record.type(),
                        command,
                        unreadable.getMessage());
                return;
            }
            server.getCommands().performCommand(parsed, command);
        }
    }
}
