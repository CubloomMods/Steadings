package com.steadings.anchor;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.steadings.Steadings;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Leaves out of a landmark's anchor settings what this game cannot show. Something another mod might provide never stops a landmark: the
 * anchor just keeps its own look, sound or lack of particle.
 */
public final class AnchorInspector {
    private static final float OBSIDIAN_RESISTANCE = 1200.0F;

    private AnchorInspector() {}

    public static AnchorSettings usable(AnchorSettings settings, Consumer<String> warnings) {
        AnchorSettings usable = settings;
        if (settings.isReal()) {
            if (settings.block().flatMap(AnchorInspector::real).isEmpty()) {
                warnings.accept("anchor: \"real\" needs a \"block\" of one part that can be placed, so it is a copy");
                usable = usable.asCopy();
            } else if (!settings.needsCopy().isEmpty()) {
                warnings.accept("anchor: a real block cannot be given " + String.join(", ", settings.needsCopy()) + ", so it is a copy");
                usable = usable.asCopy();
            }
        }
        if (!usable.isReal() && settings.block().isPresent() && disguise(settings.block().get()).isEmpty()) {
            warnings.accept("anchor: '" + settings.block().get()
                    + "' is not a full solid block of this game, so the anchor keeps its own look");
            usable = usable.withoutBlock();
        }
        if (settings.soundsLike().isPresent()
                && !BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(settings.soundsLike().get()))) {
            warnings.accept("anchor: there is no block '" + settings.soundsLike().get() + "' to sound like");
            usable = usable.withoutSoundsLike();
        }
        if (settings.particle().isPresent() && !(BuiltInRegistries.PARTICLE_TYPE.get(
                ResourceLocation.parse(settings.particle().get())) instanceof SimpleParticleType)) {
            warnings.accept("anchor: '" + settings.particle().get() + "' is not a particle that needs no settings of its own");
            usable = usable.withoutParticle();
        }
        warnIfItCannotBeDestroyed(usable, warnings);
        return usable;
    }

    /** Allowed, but worth knowing: a landmark is destroyed only by losing its anchor. */
    private static void warnIfItCannotBeDestroyed(AnchorSettings settings, Consumer<String> warnings) {
        Optional<Block> disguise = settings.block().flatMap(AnchorInspector::disguise).map(BlockState::getBlock);
        if (settings.hardness().or(() -> disguise.map(Block::defaultDestroyTime)).filter(hardness -> hardness == -1.0F).isPresent()) {
            warnings.accept("anchor: players cannot mine it; set \"hardness\" if they should");
        }
        if (settings.blastResistance().or(() -> disguise.map(Block::getExplosionResistance))
                .filter(resistance -> resistance >= OBSIDIAN_RESISTANCE).isPresent()) {
            warnings.accept("anchor: explosions cannot destroy it; set \"blastResistance\" if they should");
        }
    }

    /** A block an anchor can simply be: any in one piece, such as a flower or a lantern. */
    public static Optional<BlockState> real(String text) {
        try {
            BlockState state = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
            boolean whole = !state.isAir() && !(state.getBlock() instanceof LiquidBlock) && !(state.getBlock() instanceof AnchorBlock)
                    && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && !state.hasProperty(BlockStateProperties.BED_PART);
            return whole ? Optional.of(state) : Optional.empty();
        } catch (CommandSyntaxException unknown) {
            return Optional.empty();
        }
    }

    /** The block state an anchor can pass for: a full, solid cube drawn by its model. */
    public static Optional<BlockState> disguise(String text) {
        try {
            BlockState state = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
            // An anchor passing for an anchor would ask itself for every answer, for ever.
            boolean cube = !(state.getBlock() instanceof AnchorBlock) && state.getRenderShape() == RenderShape.MODEL
                    && state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            return cube ? Optional.of(state) : Optional.empty();
        } catch (CommandSyntaxException unknown) {
            return Optional.empty();
        } catch (RuntimeException broken) {
            // A modded block may expect a real world around it. That costs its disguise, not the landmark or the chunk.
            Steadings.LOG.warn("Could not inspect the block '{}' for an anchor disguise", text, broken);
            return Optional.empty();
        }
    }
}
