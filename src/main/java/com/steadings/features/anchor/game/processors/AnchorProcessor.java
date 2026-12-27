package com.steadings.features.anchor.game.processors;

import static com.steadings.core.constants.Constants.Log.LOG;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.features.anchor.AnchorSlice;
import com.steadings.features.anchor.data.parsers.AnchorSettingsParser;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.game.mappers.AnchorSettingsMapper;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Puts the anchor, or the block a landmark names for it, at its position in the building. It is
 * saved with the generated structure as part of its piece's processors.
 */
public final class AnchorProcessor extends StructureProcessor {
    /** How the processor is saved with a generated structure. */
    public static final MapCodec<AnchorProcessor> CODEC =
            RecordCodecBuilder.mapCodec(i ->
                    i.group(
                                    Codec.STRING
                                            .fieldOf("anchor")
                                            .forGetter(
                                                    (AnchorProcessor processor) -> processor.saved),
                                    BlockPos.CODEC
                                            .optionalFieldOf("at")
                                            .forGetter((AnchorProcessor processor) -> processor.at))
                            .apply(i, AnchorProcessor::new));

    /** The anchor's settings as the text they are saved as. */
    private final String saved;

    /** The settings read from that text. */
    private final AnchorSettingsEntity settings;

    /** Where the anchor goes, counted in the template. */
    private final Optional<BlockPos> at;

    /** Places the anchor at a position counted in the template, from its saved settings. */
    public AnchorProcessor(String saved, Optional<BlockPos> at) {
        this.saved = saved;
        this.at = at;
        this.settings = AnchorSettingsParser.saved(saved, LOG::warn);
    }

    @Override
    public StructureTemplate.StructureBlockInfo process(
            LevelReader level,
            BlockPos offset,
            BlockPos pivot,
            StructureTemplate.StructureBlockInfo original,
            StructureTemplate.StructureBlockInfo current,
            StructurePlaceSettings placement,
            StructureTemplate template) {
        // The original block is still where the template has it, before turning.
        if (at.filter(original.pos()::equals).isEmpty() || settings.keepsBlock()) return current;
        BlockState block =
                settings.block()
                        .flatMap(AnchorSettingsMapper::block)
                        .orElseGet(() -> AnchorSlice.ANCHOR.get().defaultBlockState());
        return new StructureTemplate.StructureBlockInfo(
                current.pos(), block.rotate(placement.getRotation()), null);
    }

    /** Where the anchor goes, counted in the template. */
    public Optional<BlockPos> position() {
        return at;
    }

    /** The anchor settings this processor was made with. */
    public AnchorSettingsEntity settings() {
        return settings;
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return AnchorSlice.ANCHOR_PROCESSOR.get();
    }
}
