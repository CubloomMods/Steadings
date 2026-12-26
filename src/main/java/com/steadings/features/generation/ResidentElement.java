package com.steadings.features.generation;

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
import com.steadings.features.resident.domain.Resident;
import com.steadings.features.resident.domain.ResidentSlot;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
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
 * A single template like vanilla's that also carries the residents of its slots and where they
 * stand. Both are part of the element, so they are saved with the generated structure; residents
 * spawn later, on the server thread (see ResidentLifecycle).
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
                                                    (ResidentElement element) -> element.reactions),
                                    Codec.unboundedMap(Codec.STRING, BlockPos.CODEC.listOf())
                                            .optionalFieldOf("at", Map.of())
                                            .forGetter((ResidentElement element) -> element.places))
                            .apply(i, ResidentElement::new));

    private final Map<String, Resident> residents;
    private final String reactions;
    private final Map<String, List<BlockPos>> places;

    /** A template that carries the residents of its slots and the landmark's rules. */
    protected ResidentElement(
            Either<ResourceLocation, StructureTemplate> template,
            Holder<StructureProcessorList> processors,
            StructureTemplatePool.Projection projection,
            Optional<LiquidSettings> liquids,
            Map<String, Resident> residents,
            String reactions,
            Map<String, List<BlockPos>> places) {
        super(template, processors, projection, liquids);
        this.residents = Map.copyOf(residents);
        this.reactions = reactions;
        this.places = Map.copyOf(places);
    }

    /**
     * The piece of one variant: the template as it is, apart from its marked containers and its
     * anchor, resting rigidly on the ground.
     */
    public static ResidentElement of(
            ResourceLocation template,
            Map<String, Resident> residents,
            Map<String, List<BlockPos>> places,
            Map<BlockPos, ResourceLocation> containers,
            String reactions,
            String anchor) {
        List<StructureProcessor> processors = new ArrayList<>();
        processors.add(new AnchorProcessor(anchor));
        if (!containers.isEmpty()) processors.add(new LootContainerProcessor(containers));
        return new ResidentElement(
                Either.left(template),
                Holder.direct(new StructureProcessorList(processors)),
                StructureTemplatePool.Projection.RIGID,
                Optional.empty(),
                residents,
                reactions,
                places);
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

    /** A slot for every position that has a resident, once placed at an origin and rotation. */
    public List<ResidentSlot> slots(BlockPos origin, Rotation rotation) {
        StructurePlaceSettings turned = new StructurePlaceSettings().setRotation(rotation);
        List<ResidentSlot> slots = new ArrayList<>();
        new TreeMap<>(places)
                .forEach((name, positions) -> {
                    Resident resident = residents.get(name);
                    if (resident == null) return;
                    positions.forEach(position ->
                            slots.add(
                                    new ResidentSlot(
                                            name,
                                            LandmarkSavedData.point(
                                                    StructureTemplate.calculateRelativePosition(
                                                                    turned, position)
                                                            .offset(origin)),
                                            rotation.ordinal(),
                                            resident)));
                });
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
