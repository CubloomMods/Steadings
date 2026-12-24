package com.steadings.anchor;

import com.steadings.Steadings;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.common.world.AuxiliaryLightManager;

import java.util.Optional;

/**
 * The anchor's disguise, saved with the chunk and sent to clients, which have no landmark files. It is kept as the text of the landmark
 * file's {@code anchor} object; an anchor without it is plain.
 */
public final class AnchorBlockEntity extends BlockEntity {
    /** The disguise, for the client's anchor model. NeoForge's model data classes are there on a dedicated server too. */
    public static final ModelProperty<BlockState> DISGUISE = new ModelProperty<>();
    static final String SETTINGS_KEY = "anchor";

    private AnchorSettings settings = AnchorSettings.NONE;
    private Optional<BlockState> disguise = Optional.empty();

    public AnchorBlockEntity(BlockPos pos, BlockState state) {
        super(Steadings.ANCHOR_ENTITY.get(), pos, state);
    }

    public AnchorSettings settings() {
        return settings;
    }

    /** The block it passes for, when its settings name one this game can show. */
    public Optional<BlockState> disguise() {
        return disguise;
    }

    /** The disguise turns into another block, as grass into dirt; one the anchor cannot pass for leaves the look as it was. */
    void change(BlockState next) {
        String text = BlockStateParser.serialize(next);
        if (level == null || AnchorInspector.disguise(text).isEmpty()) return;
        settings = settings.withBlock(text);
        disguise = Optional.of(next);
        setChanged();
        light();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        settings = tag.contains(SETTINGS_KEY, Tag.TAG_STRING)
                ? AnchorSettingsParser.saved(tag.getString(SETTINGS_KEY))
                : AnchorSettings.NONE;
        disguise = settings.block().flatMap(AnchorInspector::disguise);
        light();
        redraw();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        light();
    }

    /**
     * The light an anchor gives off depends on its data, which the light engine cannot ask for from its thread, so it is handed to
     * NeoForge's light manager. The server's is saved with the chunk; a client's is sent with a whole chunk only, so it is also set
     * there as the data arrives.
     */
    private void light() {
        if (level == null) return;
        AuxiliaryLightManager lights = level.getAuxLightManager(worldPosition);
        if (lights == null) return;
        lights.setLightAt(worldPosition, settings.light().orElseGet(() -> disguise
                .map(state -> state.getLightEmission(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)).orElse(0)));
    }

    @Override
    public ModelData getModelData() {
        return disguise.map(state -> ModelData.of(DISGUISE, state)).orElse(ModelData.EMPTY);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!settings.isEmpty()) tag.putString(SETTINGS_KEY, settings.json());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Data that arrives for an anchor a client has already drawn has to be drawn again. */
    private void redraw() {
        if (level == null || !level.isClientSide) return;
        requestModelDataUpdate();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }
}
