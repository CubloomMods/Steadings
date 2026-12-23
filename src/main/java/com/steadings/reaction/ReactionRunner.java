package com.steadings.reaction;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.steadings.Steadings;
import com.steadings.event.LandmarkEvent;
import com.steadings.instance.LandmarkRecord;
import com.steadings.instance.LandmarkSavedData;
import com.steadings.resident.ResidentSlot;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Optional;

/** Carries out a landmark's reactions to an event. Server thread only; loads no chunk. */
public final class ReactionRunner {
    /** What a command block has: enough to give, teleport and summon, not to stop the server or manage players. */
    private static final int COMMAND_PERMISSION = 2;

    public void react(MinecraftServer server, LandmarkEvent event) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(event.dimension())));
        if (level == null) return;
        LandmarkSavedData data = LandmarkSavedData.of(level);
        data.index().get(event.type(), event.startChunk()).filter(record -> !record.reactions().isEmpty()).ifPresent(record -> {
            Scene scene = new Scene(server, level, data, record, event);
            ReactionEngine.run(record.reactions(), record.memory(), scene.trigger(), scene,
                    (action, failed) -> Steadings.LOG.error("Landmark '{}': {} failed", record.type(), action, failed));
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

        private Scene(MinecraftServer server, ServerLevel level, LandmarkSavedData data, LandmarkRecord record, LandmarkEvent event) {
            this.server = server;
            this.level = level;
            this.data = data;
            this.record = record;
            this.event = event;
            this.player = event.player().map(uuid -> server.getPlayerList().getPlayer(uuid));
        }

        private Trigger trigger() {
            return new Trigger(event.kind(), event.resident().map(LandmarkEvent.ResidentRef::slot), event.player(),
                    player.map(online -> online.getGameProfile().getName()).filter(CommandText::safeName),
                    event.afterDestruction(), server.overworld().getGameTime());
        }

        @Override
        public Optional<Step> prepare(Action action) {
            if (action instanceof Action.Say say) return say(say);
            if (action instanceof Action.Command command) return Optional.of(command(command));
            return Optional.empty();
        }

        @Override
        public Runnable restorePoint() {
            return Step.NOTHING;
        }

        @Override
        public void changed() {
            data.setDirty();
        }

        @Override
        public boolean save() {
            boolean saved = data.commit(level);
            if (!saved) {
                Steadings.LOG.error("Landmark '{}': its state could not be saved, so its reactions to this {} do not run",
                        record.type(), event.kind());
            }
            return saved;
        }

        /** Said to the responsible player, if they are online and the one named as saying it is around. */
        private Optional<Step> say(Action.Say say) {
            if (player.isEmpty()) return Optional.empty();
            ServerPlayer to = player.get();
            String text = CommandText.fill(say.text(), Map.of("player", to.getGameProfile().getName()));
            Component message = Component.literal(text);
            if (say.speaker().isPresent()) {
                Optional<Entity> speaker = living(say.speaker().get());
                if (speaker.isEmpty()) return Optional.empty();
                message = Component.literal("<").append(speaker.get().getDisplayName()).append("> ").append(message);
            }
            Component said = message;
            return Optional.of(new Step(Step.NOTHING, () -> to.sendSystemMessage(said), false));
        }

        /** A loaded, living resident of a slot, in whatever dimension it has got to. */
        private Optional<Entity> living(String slot) {
            for (ResidentSlot candidate : record.slots()) {
                if (!candidate.name().equals(slot) || !candidate.alive()) continue;
                for (ServerLevel where : server.getAllLevels()) {
                    Entity entity = candidate.occupant().map(where::getEntity).orElse(null);
                    if (entity != null && entity.isAlive()) return Optional.of(entity);
                }
            }
            return Optional.empty();
        }

        /**
         * The server is the sender, with no entity: a command cannot borrow the player's permissions, not even those a mod keeps per
         * player. It names the player through placeholders.
         */
        private Step command(Action.Command command) {
            BlockPos at = LandmarkSavedData.blockPos(record.position());
            String text = CommandText.fill(command.command(), Map.of(
                    "player", player.map(online -> online.getGameProfile().getName()).orElse(""),
                    "uuid", event.player().map(Object::toString).orElse(""),
                    "x", Integer.toString(at.getX()), "y", Integer.toString(at.getY()), "z", Integer.toString(at.getZ()),
                    "dimension", event.dimension()));
            return new Step(Step.NOTHING, () -> execute(at, text.startsWith("/") ? text.substring(1) : text), true);
        }

        private void execute(BlockPos at, String command) {
            CommandSourceStack source = server.createCommandSourceStack().withLevel(level).withPosition(Vec3.atBottomCenterOf(at))
                    .withPermission(COMMAND_PERMISSION).withSuppressedOutput()
                    .withCallback((success, result) -> {
                        if (!success) Steadings.LOG.warn("Landmark '{}': the command '{}' failed", record.type(), command);
                    });
            // Output is suppressed, so a command that cannot even be read would otherwise vanish without a word.
            ParseResults<CommandSourceStack> parsed = server.getCommands().getDispatcher().parse(command, source);
            CommandSyntaxException unreadable = Commands.getParseException(parsed);
            if (unreadable != null) {
                Steadings.LOG.warn("Landmark '{}': the command '{}' cannot run: {}", record.type(), command, unreadable.getMessage());
                return;
            }
            server.getCommands().performCommand(parsed, command);
        }
    }
}
