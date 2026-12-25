package com.steadings.features.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.steadings.Steadings;
import java.util.Map;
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
 * Gives each marked container its loot table as the template is placed: the marker name goes and
 * "LootTable" is set, nothing else. Minecraft does the rest, as for its own structures: it adds the
 * seed, places the block with the chunk that holds it and fills the container when it is first
 * used. It is saved with the generated structure as part of its piece's processors.
 */
public final class LootContainerProcessor extends StructureProcessor {
    /** How the processor is saved with a generated structure. */
    public static final MapCodec<LootContainerProcessor> CODEC =
            Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC)
                    .fieldOf("loot")
                    .xmap(LootContainerProcessor::new, processor -> processor.loot);

    private final Map<String, ResourceLocation> loot;

    /**
     * @param loot loot table ids by marker name
     */
    public LootContainerProcessor(Map<String, ResourceLocation> loot) {
        this.loot = Map.copyOf(loot);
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
        CompoundTag data = current.nbt();
        if (data == null) return current;
        ResourceLocation table = ContainerName.marked(data).map(loot::get).orElse(null);
        if (table == null || !LootContainers.takesLoot(current.state())) return current;
        CompoundTag changed = data.copy();
        ContainerName.remove(changed);
        changed.putString(RandomizableContainer.LOOT_TABLE_TAG, table.toString());
        return new StructureTemplate.StructureBlockInfo(current.pos(), current.state(), changed);
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return Steadings.LOOT_CONTAINER_PROCESSOR.get();
    }
}
