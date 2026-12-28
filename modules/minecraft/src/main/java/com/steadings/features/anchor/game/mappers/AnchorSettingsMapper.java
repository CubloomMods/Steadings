package com.steadings.features.anchor.game.mappers;

import static com.steadings.core.constants.Constants.Anchor.OBSIDIAN_RESISTANCE;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.game.blocks.AnchorBlock;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * Leaves out of a landmark's anchor settings what this game does not have. Something another mod
 * might provide never stops a landmark: the plain anchor is kept, or the block keeps its own sound
 * or gets no particle.
 */
public final class AnchorSettingsMapper {

    /** No instances: only static members. */
    private AnchorSettingsMapper() {}

    /**
     * The settings without what this game does not have. Each thing left out is reported to {@code
     * warnings}.
     */
    public static AnchorSettingsEntity usable(
            AnchorSettingsEntity settings, Consumer<String> warnings) {
        AnchorSettingsEntity usable = settings;
        if (settings.block().isPresent()
                && !settings.keepsBlock()
                && block(settings.block().get()).isEmpty()) {
            warnings.accept(
                    "anchor: '"
                            + settings.block().get()
                            + "' is not a block of this game that can be placed in one piece, so the plain anchor is kept");
            usable = usable.withoutBlock();
        }
        if (settings.soundsLike().isPresent()
                && !BuiltInRegistries.BLOCK.containsKey(
                        ResourceLocation.parse(settings.soundsLike().get()))) {
            warnings.accept(
                    "anchor: there is no block '"
                            + settings.soundsLike().get()
                            + "' to sound like");
            usable = usable.withoutSoundsLike();
        }
        if (settings.particle().isPresent()
                && !(BuiltInRegistries.PARTICLE_TYPE.get(
                                ResourceLocation.parse(settings.particle().get()))
                        instanceof SimpleParticleType)) {
            warnings.accept(
                    "anchor: '"
                            + settings.particle().get()
                            + "' is not a particle that needs no settings of its own");
            usable = usable.withoutParticle();
        }
        warnIfItCannotBeDestroyed(usable, warnings);
        return usable;
    }

    /**
     * Allowed, but worth knowing: a landmark is destroyed only by losing its anchor. Said only of
     * what the block brings by itself: a value the file sets was meant.
     */
    private static void warnIfItCannotBeDestroyed(
            AnchorSettingsEntity settings, Consumer<String> warnings) {
        Optional<Block> named =
                settings.block().flatMap(AnchorSettingsMapper::block).map(BlockState::getBlock);
        if (settings.hardness().isEmpty()
                && named.map(Block::defaultDestroyTime)
                        .filter(hardness -> hardness == -1.0F)
                        .isPresent()) {
            warnings.accept("anchor: players cannot mine it; set \"hardness\" if they should");
        }
        if (settings.blastResistance().isEmpty()
                && named.map(Block::getExplosionResistance)
                        .filter(resistance -> resistance >= OBSIDIAN_RESISTANCE)
                        .isPresent()) {
            warnings.accept(
                    "anchor: explosions cannot destroy it; set \"blastResistance\" if they should");
        }
    }

    /** A block an anchor can be: any in one piece, such as a flower or a lantern. */
    public static Optional<BlockState> block(String text) {
        try {
            BlockState state =
                    BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false)
                            .blockState();
            boolean whole =
                    !state.isAir()
                            && !(state.getBlock() instanceof LiquidBlock)
                            && !(state.getBlock() instanceof AnchorBlock)
                            && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                            && !state.hasProperty(BlockStateProperties.BED_PART)
                            // Half of a double chest: the other half would not be the anchor.
                            && !(state.hasProperty(BlockStateProperties.CHEST_TYPE)
                                    && state.getValue(BlockStateProperties.CHEST_TYPE)
                                            != ChestType.SINGLE);
            return whole ? Optional.of(state) : Optional.empty();
        } catch (CommandSyntaxException unknown) {
            return Optional.empty();
        }
    }
}
