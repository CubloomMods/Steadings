package com.steadings.features.resident.integration;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.Steadings;
import com.steadings.features.anchor.domain.AnchorSettings;
import com.steadings.features.anchor.integration.AnchorProcessor;
import com.steadings.features.instance.LandmarkSavedData;
import com.steadings.features.loot.LootContainerProcessor;
import com.steadings.features.resident.data.ResidentCodec;
import com.steadings.features.resident.domain.Markers;
import com.steadings.features.resident.domain.Resident;
import com.steadings.features.resident.domain.ResidentSlot;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * A single template like vanilla's that also carries the residents of its slots, which structure
 * blocks in DATA mode with metadata "steadings:<slot>" mark. The residents are part of the element,
 * so they are saved with the generated structure; they spawn later, on the server thread (see
 * ResidentLifecycle). Vanilla's placement leaves the markers out of the world.
 */
public class ResidentElement extends SinglePoolElement {
    /** How the pool element is read from and written to world generation files. */
    public static final MapCodec<ResidentElement> CODEC =
            RecordCodecBuilder.mapCodec(i ->
                    i.group(
                                    templateCodec(),
                                    processorsCodec(),
                                    projectionCodec(),
                                    overrideLiquidSettingsCodec(),
                                    Codec.unboundedMap(Codec.STRING, ResidentCodec.CODEC)
                                            .optionalFieldOf("residents", Map.of())
                                            .forGetter(
                                                    (ResidentElement element) -> element.residents),
                                    Codec.STRING
                                            .optionalFieldOf("reactions", "")
                                            .forGetter(
                                                    (ResidentElement element) -> element.reactions))
                            .apply(i, ResidentElement::new));

    private final Map<String, Resident> residents;
    private final String reactions;

    /** A template that carries the residents of its slots and the landmark's rules. */
    protected ResidentElement(
            Either<ResourceLocation, StructureTemplate> template,
            Holder<StructureProcessorList> processors,
            StructureTemplatePool.Projection projection,
            Optional<LiquidSettings> liquids,
            Map<String, Resident> residents,
            String reactions) {
        super(template, processors, projection, liquids);
        this.residents = Map.copyOf(residents);
        this.reactions = reactions;
    }

    /**
     * The piece of one variant: the template as it is, apart from its marked containers and its
     * anchor, resting rigidly on the ground.
     */
    public static ResidentElement of(
            ResourceLocation template,
            Map<String, Resident> residents,
            Map<String, ResourceLocation> loot,
            String reactions,
            String anchor) {
        List<StructureProcessor> processors = new ArrayList<>();
        processors.add(new AnchorProcessor(anchor));
        if (!loot.isEmpty()) processors.add(new LootContainerProcessor(loot));
        return new ResidentElement(
                Either.left(template),
                Holder.direct(new StructureProcessorList(processors)),
                StructureTemplatePool.Projection.RIGID,
                Optional.empty(),
                residents,
                reactions);
    }

    /** The landmark's reactions as saved text, empty without any. */
    public String reactions() {
        return reactions;
    }

    /** What the landmark asks of its anchor. */
    public AnchorSettings anchor() {
        return processors.value().list().stream()
                .filter(processor -> processor instanceof AnchorProcessor)
                .map(processor -> ((AnchorProcessor) processor).settings())
                .findFirst()
                .orElse(AnchorSettings.NONE);
    }

    /** The template's id, which names the variant this piece is. */
    public Optional<ResourceLocation> templateId() {
        return template.left();
    }

    /** The template's size before any rotation. */
    public Vec3i size(StructureTemplateManager manager) {
        return template.map(manager::getOrCreate, direct -> direct).getSize();
    }

    /**
     * A slot for every marker that has a resident, once the template is placed at a position and
     * rotation.
     */
    public List<ResidentSlot> slots(
            StructureTemplateManager manager, BlockPos origin, Rotation rotation) {
        List<ResidentSlot> slots = new ArrayList<>();
        for (StructureTemplate.StructureBlockInfo marker :
                blocks(manager, origin, rotation, Blocks.STRUCTURE_BLOCK)) {
            if (marker.nbt() == null || !marker.nbt().getString("mode").equals("DATA")) continue;
            Markers.slotOf(marker.nbt().getString("metadata"))
                    .filter(residents::containsKey)
                    .ifPresent(name ->
                            slots.add(
                                    new ResidentSlot(
                                            name,
                                            LandmarkSavedData.point(marker.pos()),
                                            rotation.ordinal(),
                                            residents.get(name))));
        }
        return slots;
    }

    /** Where this template has a block once placed at a position and rotation. */
    public List<BlockPos> positions(
            StructureTemplateManager manager, BlockPos origin, Rotation rotation, Block block) {
        return blocks(manager, origin, rotation, block).stream()
                .map(StructureTemplate.StructureBlockInfo::pos)
                .toList();
    }

    private List<StructureTemplate.StructureBlockInfo> blocks(
            StructureTemplateManager manager, BlockPos origin, Rotation rotation, Block block) {
        StructureTemplate placed = this.template.map(manager::getOrCreate, direct -> direct);
        return placed.filterBlocks(
                origin, new StructurePlaceSettings().setRotation(rotation), block);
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
