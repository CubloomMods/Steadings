package com.steadings.features.generation.integration;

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
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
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

    /** Who lives in this building, by slot name. */
    private final Map<String, Resident> residents;

    /** The reaction rules as the text they are saved as. */
    private final String reactions;

    /** The positions of each resident slot, counted in the template. */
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
     * Makes the piece of one variant: the template as it is, apart from the containers at its loot
     * positions and its anchor, resting rigidly on the ground.
     */
    public static ResidentElement of(
            ResourceLocation template,
            Map<String, Resident> residents,
            Map<String, List<BlockPos>> places,
            Map<BlockPos, ResourceLocation> containers,
            String reactions,
            String anchor,
            Optional<BlockPos> anchorAt) {
        List<StructureProcessor> processors = new ArrayList<>();
        processors.add(new AnchorProcessor(anchor, anchorAt));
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

    /** Where the anchor is once placed at an origin and rotation, if this building has one. */
    public Optional<BlockPos> anchorPosition(BlockPos origin, Rotation rotation) {
        StructurePlaceSettings turned = new StructurePlaceSettings().setRotation(rotation);
        return processors.value().list().stream()
                .filter(processor -> processor instanceof AnchorProcessor)
                .flatMap(processor -> ((AnchorProcessor) processor).position().stream())
                .findFirst()
                .map(at -> StructureTemplate.calculateRelativePosition(turned, at).offset(origin));
    }

    /**
     * The state of the block the template has at the anchor's position, not turned, for a landmark
     * that keeps it as its anchor.
     */
    public Optional<BlockState> keptBlock(
            StructureTemplateManager manager, HolderGetter<Block> blocks) {
        Optional<BlockPos> at =
                processors.value().list().stream()
                        .filter(processor -> processor instanceof AnchorProcessor)
                        .flatMap(processor -> ((AnchorProcessor) processor).position().stream())
                        .findFirst();
        if (at.isEmpty()) return Optional.empty();
        CompoundTag saved =
                template.map(manager::getOrCreate, direct -> direct).save(new CompoundTag());
        ListTag palette =
                saved.contains("palettes", Tag.TAG_LIST)
                        ? saved.getList("palettes", Tag.TAG_LIST).getList(0)
                        : saved.getList("palette", Tag.TAG_COMPOUND);
        ListTag placed = saved.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < placed.size(); i++) {
            CompoundTag block = placed.getCompound(i);
            ListTag pos = block.getList("pos", Tag.TAG_INT);
            if (at.get().equals(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2))))
                return Optional.of(
                        NbtUtils.readBlockState(
                                blocks, palette.getCompound(block.getInt("state"))));
        }
        return Optional.empty();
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

    /**
     * Minecraft's settings with the anchor's processor first: structure blocks and jigsaws that
     * turn into nothing are dropped before later processors, and the anchor would go with them.
     */
    @Override
    protected StructurePlaceSettings getSettings(
            Rotation rotation,
            BoundingBox box,
            LiquidSettings liquidSettings,
            boolean keepJigsaws) {
        StructurePlaceSettings settings =
                super.getSettings(rotation, box, liquidSettings, keepJigsaws);
        List<StructureProcessor> order = settings.getProcessors();
        processors.value().list().stream()
                .filter(processor -> processor instanceof AnchorProcessor)
                .forEach(anchor -> {
                    order.remove(anchor);
                    order.add(0, anchor);
                });
        return settings;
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
