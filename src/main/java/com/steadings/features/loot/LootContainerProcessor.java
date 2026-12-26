package com.steadings.features.loot;

import com.mojang.serialization.MapCodec;
import com.steadings.Steadings;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Sets "LootTable" on the container at each loot position as a template is placed. Minecraft fills
 * it on first use; this is saved with the structure among its piece's processors.
 */
public final class LootContainerProcessor extends StructureProcessor {
    /** How the processor is saved with a generated structure. */
    public static final MapCodec<LootContainerProcessor> CODEC =
            ContainerTable.CODEC
                    .listOf()
                    .optionalFieldOf("containers", List.of())
                    .xmap(LootContainerProcessor::read, LootContainerProcessor::saved);

    /** The table of each container, by its position in the template. */
    private final Map<BlockPos, ResourceLocation> containers;

    /**
     * @param containers loot table ids by position in the template
     */
    public LootContainerProcessor(Map<BlockPos, ResourceLocation> containers) {
        this.containers = Map.copyOf(containers);
    }

    /** The processor for what was saved. */
    private static LootContainerProcessor read(List<ContainerTable> saved) {
        return new LootContainerProcessor(
                saved.stream()
                        .collect(Collectors.toMap(ContainerTable::at, ContainerTable::table)));
    }

    /** The containers in the form they are saved. */
    private List<ContainerTable> saved() {
        return containers.entrySet().stream()
                .map(entry -> new ContainerTable(entry.getKey(), entry.getValue()))
                .toList();
    }

    @Override
    public StructureTemplate.StructureBlockInfo process(
            LevelReader level,
            BlockPos offset,
            BlockPos pivot,
            StructureTemplate.StructureBlockInfo original,
            StructureTemplate.StructureBlockInfo current,
            StructurePlaceSettings settings,
            StructureTemplate template) {
        // The original block is still where the template has it, before turning.
        ResourceLocation table = containers.get(original.pos());
        if (table == null || !LootContainers.takesLoot(current.state())) return current;
        CompoundTag data = current.nbt() == null ? new CompoundTag() : current.nbt().copy();
        data.putString(RandomizableContainer.LOOT_TABLE_TAG, table.toString());
        return new StructureTemplate.StructureBlockInfo(current.pos(), current.state(), data);
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return Steadings.LOOT_CONTAINER_PROCESSOR.get();
    }
}
