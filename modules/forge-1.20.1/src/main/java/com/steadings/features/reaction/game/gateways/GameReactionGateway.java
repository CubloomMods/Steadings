package com.steadings.features.reaction.game.gateways;

import static com.steadings.core.constants.Constants.Log.LOG;
import static com.steadings.core.constants.Constants.Mod.TICKS_PER_SECOND;
import static com.steadings.core.constants.Constants.Reaction.COMMAND_PERMISSION;
import static com.steadings.core.constants.Constants.Resident.FOREVER;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.steadings.core.constants.Enums.Audience;
import com.steadings.core.constants.Enums.GrudgeStance;
import com.steadings.features.landmark.domain.entities.LandmarkEventEntity;
import com.steadings.features.landmark.domain.entities.LandmarkRecordEntity;
import com.steadings.features.landmark.domain.entities.ResidentRefEntity;
import com.steadings.features.landmark.domain.repositories.LandmarkRepository;
import com.steadings.features.reaction.domain.caches.SpawnOrderCache;
import com.steadings.features.reaction.domain.dtos.TriggerDto;
import com.steadings.features.reaction.domain.entities.ActionEntity;
import com.steadings.features.reaction.domain.entities.AttackActionEntity;
import com.steadings.features.reaction.domain.entities.CommandActionEntity;
import com.steadings.features.reaction.domain.entities.FleeActionEntity;
import com.steadings.features.reaction.domain.entities.LeaveActionEntity;
import com.steadings.features.reaction.domain.entities.SayActionEntity;
import com.steadings.features.reaction.domain.entities.SpawnActionEntity;
import com.steadings.features.reaction.domain.entities.StepEntity;
import com.steadings.features.reaction.domain.entities.TargetsEntity;
import com.steadings.features.reaction.domain.formatters.CommandFormatter;
import com.steadings.features.reaction.domain.gateways.ReactionGateway;
import com.steadings.features.reaction.game.services.ReinforcementSpawnService;
import com.steadings.features.resident.domain.entities.GrudgeEntity;
import com.steadings.features.resident.domain.entities.ResidentSlotEntity;
import com.steadings.features.resident.game.services.DepartureService;
import com.steadings.shared.game.mappers.PointMapper;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.phys.Vec3;

/** One event at one landmark. */
public final class GameReactionGateway implements ReactionGateway {
    /** The running server. */
    private final MinecraftServer server;

    /** The landmark's dimension. */
    private final ServerLevel level;

    /** The dimension's landmark state. */
    private final LandmarkRepository data;

    /** The landmark. */
    private final LandmarkRecordEntity record;

    /** The event being answered. */
    private final LandmarkEventEntity event;

    /** The responsible player, while online. */
    private final Optional<ServerPlayer> player;

    /** Brings the reinforcements this event causes. */
    private final ReinforcementSpawnService reinforcements;

    /** Prepares to answer one event at one landmark. */
    public GameReactionGateway(
            MinecraftServer server,
            ServerLevel level,
            LandmarkRepository data,
            LandmarkRecordEntity record,
            LandmarkEventEntity event,
            SpawnOrderCache spawnOrder) {
        this.server = server;
        this.level = level;
        this.data = data;
        this.record = record;
        this.event = event;
        this.player = event.player().map(uuid -> server.getPlayerList().getPlayer(uuid));
        this.reinforcements =
                new ReinforcementSpawnService(server, level, data, record, event, spawnOrder);
    }

    /** What the rules are matched against. */
    public TriggerDto trigger() {
        return new TriggerDto(
                event.kind(),
                event.resident().map(ResidentRefEntity::slot),
                event.player(),
                player.map(online -> online.getGameProfile().getName())
                        .filter(CommandFormatter::safeName),
                event.afterDestruction(),
                server.overworld().getGameTime());
    }

    @Override
    public Optional<StepEntity> prepare(String place, ActionEntity action) {
        if (action instanceof SpawnActionEntity spawn) return reinforcements.prepare(place, spawn);
        if (action instanceof SayActionEntity say) return say(say);
        if (action instanceof CommandActionEntity command) return Optional.of(command(command));
        if (action instanceof LeaveActionEntity leave) return leave(leave);
        if (action instanceof AttackActionEntity attack) {
            return grudge(attack.who(), GrudgeStance.ATTACK, attack.seconds(), attack.ignoreHome());
        }
        if (action instanceof FleeActionEntity flee)
            return grudge(flee.who(), GrudgeStance.FLEE, flee.seconds(), false);
        return Optional.empty();
    }

    @Override
    public Runnable restorePoint() {
        List<Runnable> slots =
                record.slots().stream().map(ResidentSlotEntity::restorePoint).toList();
        return () -> slots.forEach(Runnable::run);
    }

    @Override
    public void changed() {
        data.setDirty();
    }

    @Override
    public boolean save() {
        boolean saved = data.commit();
        if (!saved) {
            LOG.error(
                    "Landmark '{}': its state could not be saved, so its reactions to this {} do not run",
                    record.type(),
                    event.kind());
        }
        return saved;
    }

    /**
     * Said to the responsible player or to everyone, if the line can be said and the one named as
     * saying it is around.
     */
    private Optional<StepEntity> say(SayActionEntity say) {
        Optional<String> line =
                say.line(player.map(online -> online.getGameProfile().getName()), title());
        if (line.isEmpty()) return Optional.empty();
        Component message = Component.literal(line.get());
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
        Runnable tell =
                say.to() == Audience.ALL
                        ? () -> server.getPlayerList().broadcastSystemMessage(said, false)
                        // A line for the player alone exists only when the player is online.
                        : () -> player.orElseThrow().sendSystemMessage(said);
        return Optional.of(new StepEntity(StepEntity.NOTHING, tell, false));
    }

    /** What a message calls the landmark. */
    private String title() {
        return record.reactions().title(record.type());
    }

    /** The slots close now; whoever is loaded goes now, the others when they are next loaded. */
    private Optional<StepEntity> leave(LeaveActionEntity leave) {
        List<ResidentSlotEntity> chosen =
                chosen(leave.who()).stream().filter(ResidentSlotEntity::open).toList();
        if (chosen.isEmpty()) return Optional.empty();
        // Found before the slots close, while they still count as standing in them.
        List<Entity> there = chosen.stream().map(this::loaded).flatMap(Optional::stream).toList();
        return Optional.of(
                new StepEntity(
                        () -> chosen.forEach(ResidentSlotEntity::depart),
                        () -> there.forEach(DepartureService::remove),
                        true));
    }

    /**
     * Kept by the slot, where the residents' own goals read it, now or when they are next loaded.
     */
    private Optional<StepEntity> grudge(
            TargetsEntity who, GrudgeStance stance, Optional<Integer> seconds, boolean ignoreHome) {
        List<ResidentSlotEntity> chosen =
                chosen(who).stream().filter(ResidentSlotEntity::open).toList();
        if (event.player().isEmpty() || chosen.isEmpty()) return Optional.empty();
        long now = server.overworld().getGameTime();
        GrudgeEntity grudge =
                new GrudgeEntity(
                        event.player().get(),
                        stance,
                        seconds.map(time -> now + time * TICKS_PER_SECOND).orElse(FOREVER),
                        ignoreHome);
        return Optional.of(
                new StepEntity(
                        () ->
                                chosen.forEach(slot -> {
                                    slot.forgetPastGrudges(now);
                                    slot.hold(grudge);
                                }),
                        () -> chosen.forEach(slot -> warnIfUnable(slot, stance)),
                        false));
    }

    /** The slots an action names, in the landmark's order. */
    private List<ResidentSlotEntity> chosen(TargetsEntity who) {
        Optional<ResidentRefEntity> self = event.resident();
        return record.slots().stream()
                .filter(slot ->
                        who.all()
                                || who.slots().contains(slot.name())
                                || who.self()
                                        && self.filter(ref ->
                                                        ref.slot().equals(slot.name())
                                                                && ref.position()
                                                                        .equals(slot.position()))
                                                .isPresent())
                .toList();
    }

    /** Warns when the resident's mob cannot do what it was told. */
    private void warnIfUnable(ResidentSlotEntity slot, GrudgeStance stance) {
        loaded(slot)
                .ifPresent(entity -> {
                    boolean unable =
                            stance == GrudgeStance.FLEE
                                    ? !(entity instanceof PathfinderMob)
                                    : !(entity instanceof Mob mob)
                                            || !mob.getAttributes()
                                                            .hasAttribute(Attributes.ATTACK_DAMAGE)
                                                    && !(mob instanceof RangedAttackMob);
                    if (unable) {
                        LOG.warn(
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
    private Optional<Entity> loaded(ResidentSlotEntity slot) {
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
     * The server is the sender, with no entity: a command cannot borrow the player's permissions,
     * not even those a mod keeps per player. It names the player through placeholders.
     */
    private StepEntity command(CommandActionEntity command) {
        BlockPos at = PointMapper.blockPos(record.position());
        String text =
                CommandFormatter.fill(
                        command.command(),
                        Map.of(
                                "player",
                                player.map(online -> online.getGameProfile().getName()).orElse(""),
                                "uuid",
                                event.player().map(Object::toString).orElse(""),
                                "x",
                                Integer.toString(at.getX()),
                                "y",
                                Integer.toString(at.getY()),
                                "z",
                                Integer.toString(at.getZ()),
                                "dimension",
                                event.dimension(),
                                "landmark",
                                title()));
        return new StepEntity(
                StepEntity.NOTHING,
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
                        .withCallback((context, success, result) -> {
                            if (!success)
                                LOG.warn(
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
            LOG.warn(
                    "Landmark '{}': the command '{}' cannot run: {}",
                    record.type(),
                    command,
                    unreadable.getMessage());
            return;
        }
        server.getCommands().performCommand(parsed, command);
    }
}
