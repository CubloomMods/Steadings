package com.steadings.anchor;

import com.steadings.Steadings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * The anchor's disguise, saved with the chunk and sent to clients, which have no landmark files. It is kept as the text of the landmark
 * file's {@code anchor} object; an anchor without it is plain.
 */
public final class AnchorBlockEntity extends BlockEntity {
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

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        settings = tag.contains(SETTINGS_KEY, Tag.TAG_STRING)
                ? AnchorSettingsParser.saved(tag.getString(SETTINGS_KEY))
                : AnchorSettings.NONE;
        disguise = settings.block().flatMap(AnchorInspector::disguise);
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
}
