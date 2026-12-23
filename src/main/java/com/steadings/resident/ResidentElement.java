package com.steadings.resident;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.Steadings;
import com.steadings.instance.LandmarkSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A single template like vanilla's that also carries the residents of its slots, which structure blocks in DATA mode with metadata
 * "steadings:<slot>" mark. The residents are part of the element, so they are saved with the generated structure; they spawn later, on
 * the server thread (see ResidentLifecycle). Vanilla's placement leaves the markers out of the world.
 */
public class ResidentElement extends SinglePoolElement {
    private static final Codec<Resident> RESIDENT_CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("entity").forGetter((Resident resident) -> ResourceLocation.parse(resident.entity())),
            Codec.STRING.optionalFieldOf("nbt").forGetter(Resident::nbt),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("respawnSeconds").forGetter(Resident::respawnSeconds))
            .apply(i, (entity, nbt, respawn) -> new Resident(entity.toString(), nbt, respawn)));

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

    /** A slot for every marker that has a resident, once the template is placed at a position and rotation. */
    public List<ResidentSlot> slots(StructureTemplateManager manager, BlockPos origin, Rotation rotation) {
        List<ResidentSlot> slots = new ArrayList<>();
        for (StructureTemplate.StructureBlockInfo marker : blocks(manager, origin, rotation, Blocks.STRUCTURE_BLOCK)) {
            if (marker.nbt() == null || !marker.nbt().getString("mode").equals("DATA")) continue;
            Markers.slotOf(marker.nbt().getString("metadata")).filter(residents::containsKey).ifPresent(name ->
                    slots.add(new ResidentSlot(name, LandmarkSavedData.point(marker.pos()), rotation.ordinal(), residents.get(name))));
        }
        return slots;
    }

    /** Where this template has a block once placed at a position and rotation. */
    public List<BlockPos> positions(StructureTemplateManager manager, BlockPos origin, Rotation rotation, Block block) {
        return blocks(manager, origin, rotation, block).stream().map(StructureTemplate.StructureBlockInfo::pos).toList();
    }

    private List<StructureTemplate.StructureBlockInfo> blocks(StructureTemplateManager manager, BlockPos origin, Rotation rotation,
                                                              Block block) {
        StructureTemplate placed = this.template.map(manager::getOrCreate, direct -> direct);
        return placed.filterBlocks(origin, new StructurePlaceSettings().setRotation(rotation), block);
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
