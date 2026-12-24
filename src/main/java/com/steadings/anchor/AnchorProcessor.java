package com.steadings.anchor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.steadings.Steadings;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Gives a template's anchor its landmark's settings as it is placed, turning the disguise with the building. Whatever a template saved
 * on its anchor is replaced, so a template copied from a generated landmark does not bring that one's disguise. It is saved with the
 * generated structure as part of its piece's processors.
 */
public final class AnchorProcessor extends StructureProcessor {
    public static final MapCodec<AnchorProcessor> CODEC = Codec.STRING.fieldOf("anchor")
            .xmap(AnchorProcessor::new, processor -> processor.saved);

    private final String saved;
    private final AnchorSettings settings;

    /** @param saved the text of the landmark's anchor settings, empty without any */
    public AnchorProcessor(String saved) {
        this.saved = saved;
        this.settings = AnchorSettingsParser.saved(saved);
    }

    @Override
    public StructureTemplate.StructureBlockInfo process(LevelReader level, BlockPos offset, BlockPos pivot,
                                                        StructureTemplate.StructureBlockInfo original,
                                                        StructureTemplate.StructureBlockInfo current,
                                                        StructurePlaceSettings placement, StructureTemplate template) {
        if (!current.state().is(Steadings.ANCHOR.get())) return current;
        if (settings.isReal()) {
            var real = settings.block().flatMap(AnchorInspector::real);
            if (real.isPresent()) {
                return new StructureTemplate.StructureBlockInfo(current.pos(), real.get().rotate(placement.getRotation()), null);
            }
        }
        if (settings.isEmpty() && current.nbt() == null) return current;
        CompoundTag data = current.nbt() == null ? new CompoundTag() : current.nbt().copy();
        data.remove(AnchorBlockEntity.SETTINGS_KEY);
        if (!settings.isEmpty()) data.putString(AnchorBlockEntity.SETTINGS_KEY, turned(placement.getRotation()).json());
        return new StructureTemplate.StructureBlockInfo(current.pos(), current.state(), data);
    }

    public AnchorSettings settings() {
        return settings;
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return Steadings.ANCHOR_PROCESSOR.get();
    }

    private AnchorSettings turned(Rotation rotation) {
        return settings.block().flatMap(AnchorInspector::disguise)
                .map(state -> settings.withBlock(BlockStateParser.serialize(state.rotate(rotation))))
                .orElse(settings);
    }
}
