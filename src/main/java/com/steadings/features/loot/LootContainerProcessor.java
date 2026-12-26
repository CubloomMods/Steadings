package com.steadings.features.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
 * Gives the container at each of a building's loot positions its table as the template is placed:
 * "LootTable" is set, nothing else. Minecraft does the rest, as for its own structures: it adds the
 * seed, places the block with the chunk that holds it and fills the container when it is first
 * used. It is saved with the generated structure as part of its piece's processors.
 */
public final class LootContainerProcessor extends StructureProcessor {
    /** One container and its table, as saved. */
    private record Container(BlockPos at, ResourceLocation table) {
        private static final Codec<Container> CODEC =
                RecordCodecBuilder.create(i ->
                        i.group(
                                        BlockPos.CODEC.fieldOf("at").forGetter(Container::at),
                                        ResourceLocation.CODEC
                                                .fieldOf("table")
                                                .forGetter(Container::table))
                                .apply(i, Container::new));
    }

    /** How the processor is saved with a generated structure. */
    public static final MapCodec<LootContainerProcessor> CODEC =
            Container.CODEC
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
    private static LootContainerProcessor read(List<Container> saved) {
        return new LootContainerProcessor(
                saved.stream().collect(Collectors.toMap(Container::at, Container::table)));
    }

    /** The containers in the form they are saved. */
    private List<Container> saved() {
        return containers.entrySet().stream()
                .map(entry -> new Container(entry.getKey(), entry.getValue()))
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
