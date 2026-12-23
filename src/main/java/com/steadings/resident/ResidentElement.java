package com.steadings.resident;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.Steadings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A single template like vanilla's, whose structure blocks in DATA mode with metadata "steadings:<slot>" mark resident slots. After the
 * template is placed, each marker spawns the resident of that slot (see ResidentSpawner), once. The residents are part of the element, so they are
 * loaded and saved together with the world generation that uses them.
 */
public class ResidentElement extends SinglePoolElement {
    private static final Codec<Resident> RESIDENT_CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("entity").forGetter((Resident resident) -> ResourceLocation.parse(resident.entity())),
            Codec.STRING.optionalFieldOf("nbt").forGetter(Resident::nbt))
            .apply(i, (entity, nbt) -> new Resident(entity.toString(), nbt)));

    public static final MapCodec<ResidentElement> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(templateCodec(), processorsCodec(), projectionCodec(), overrideLiquidSettingsCodec(),
                    Codec.unboundedMap(Codec.STRING, RESIDENT_CODEC).optionalFieldOf("residents", Map.of())
                            .forGetter((ResidentElement element) -> element.residents)).apply(i, ResidentElement::new));

    private final Map<String, Resident> residents;

    protected ResidentElement(Either<ResourceLocation, StructureTemplate> template, Holder<StructureProcessorList> processors,
                              StructureTemplatePool.Projection projection, Optional<LiquidSettings> liquids,
                              Map<String, Resident> residents) {
        super(template, processors, projection, liquids);
        this.residents = Map.copyOf(residents);
    }

    /**
     * Vanilla places the template and then hands the DATA markers to handleDataMarker, but it filters them through the placement
     * processors first, and one of those (the one that keeps structure blocks out of the world) removes every marker. So the markers are
     * found again here, with a plain placement that has no processors, and handled the same way.
     */
    @Override
    public boolean place(StructureTemplateManager manager, WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                         BlockPos pos, BlockPos pivot, Rotation rotation, BoundingBox box, RandomSource random, LiquidSettings liquids,
                         boolean keepJigsaws) {
        if (!super.place(manager, level, structures, generator, pos, pivot, rotation, box, random, liquids, keepJigsaws)) return false;
        StructurePlaceSettings plain = new StructurePlaceSettings().setRotation(rotation);
        for (StructureTemplate.StructureBlockInfo marker : StructureTemplate.processBlockInfos(level, pos, pivot, plain,
                getDataMarkers(manager, pos, rotation, false))) {
            handleDataMarker(level, marker, pos, rotation, random, box);
        }
        return true;
    }

    /** Where this template has a block once placed at a position and rotation. */
    public List<BlockPos> positions(StructureTemplateManager manager, BlockPos origin, Rotation rotation, Block block) {
        StructureTemplate placed = this.template.map(manager::getOrCreate, direct -> direct);
        return placed.filterBlocks(origin, new StructurePlaceSettings().setRotation(rotation), block).stream()
                .map(StructureTemplate.StructureBlockInfo::pos).toList();
    }

    @Override
    public void handleDataMarker(LevelAccessor level, StructureTemplate.StructureBlockInfo marker, BlockPos origin, Rotation rotation,
                                 RandomSource random, BoundingBox box) {
        // A structure is placed chunk by chunk and every chunk sees every marker: only the chunk that holds the marker handles it.
        if (!(level instanceof ServerLevelAccessor server) || marker.nbt() == null || !box.isInside(marker.pos())) return;
        Markers.slotOf(marker.nbt().getString("metadata")).ifPresent(slot -> {
            Resident resident = residents.get(slot);
            if (resident != null) ResidentSpawner.spawn(server, marker.pos(), rotation, slot, resident);
        });
    }

    @Override
    public StructurePoolElementType<?> getType() {
        return Steadings.RESIDENT_ELEMENT.get();
    }

    @Override
    public String toString() {
        return "Resident[" + this.template + "]";
    }
}
