package com.steadings.resident;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.steadings.Steadings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Optional;

/**
 * A single template like vanilla's, whose structure blocks in DATA mode with metadata "steadings:<slot>" mark resident slots. After the
 * template is placed, each marker spawns the resident the pack configured for that slot (see ResidentSpawner), once.
 */
public class ResidentElement extends SinglePoolElement {
    public static final MapCodec<ResidentElement> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(templateCodec(), processorsCodec(), projectionCodec(), overrideLiquidSettingsCodec()).apply(i, ResidentElement::new));

    protected ResidentElement(Either<ResourceLocation, StructureTemplate> template, Holder<StructureProcessorList> processors,
                              StructureTemplatePool.Projection projection, Optional<LiquidSettings> liquids) {
        super(template, processors, projection, liquids);
    }

    @Override
    public void handleDataMarker(LevelAccessor level, StructureTemplate.StructureBlockInfo marker, BlockPos origin, Rotation rotation,
                                 RandomSource random, BoundingBox box) {
        // A structure is placed chunk by chunk and every chunk sees every marker: only the chunk that holds the marker handles it.
        if (!(level instanceof ServerLevelAccessor server) || marker.nbt() == null || !box.isInside(marker.pos())) return;
        Markers.slotOf(marker.nbt().getString("metadata")).ifPresent(slot -> ResidentSpawner.spawn(server, marker.pos(), rotation, slot));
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
