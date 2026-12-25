package com.steadings.features.anchor.integration;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.steadings.Steadings;
import com.steadings.features.anchor.data.AnchorSettingsParser;
import com.steadings.features.anchor.domain.AnchorSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Puts the block a landmark names where its template has the anchor, turned with the building. It
 * is saved with the generated structure as part of its piece's processors.
 */
public final class AnchorProcessor extends StructureProcessor {
    /** How the processor is saved with a generated structure. */
    public static final MapCodec<AnchorProcessor> CODEC =
            Codec.STRING.fieldOf("anchor").xmap(AnchorProcessor::new, processor -> processor.saved);

    private final String saved;
    private final AnchorSettings settings;

    /**
     * @param saved the text of the landmark's anchor settings, empty without any
     */
    public AnchorProcessor(String saved) {
        this.saved = saved;
        this.settings = AnchorSettingsParser.saved(saved, Steadings.LOG::warn);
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
        if (!current.state().is(Steadings.ANCHOR.get())) return current;
        return settings.block()
                .flatMap(AnchorInspector::block)
                .map(state ->
                        new StructureTemplate.StructureBlockInfo(
                                current.pos(), state.rotate(placement.getRotation()), null))
                .orElse(current);
    }

    /** The anchor settings this processor was made with. */
    public AnchorSettings settings() {
        return settings;
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return Steadings.ANCHOR_PROCESSOR.get();
    }
}
