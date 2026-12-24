package com.steadings.anchor.client;

import com.steadings.anchor.AnchorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.common.util.TriState;

import java.util.List;

/** Draws a disguised anchor with the model of the block it passes for, and a plain one with its own. */
final class AnchorModel extends BakedModelWrapper<BakedModel> {
    /** The disguise model's own data at this position, for blocks whose look depends on their neighbours. */
    private static final ModelProperty<ModelData> DISGUISE_DATA = new ModelProperty<>();

    AnchorModel(BakedModel plain) {
        super(plain);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        BlockState disguise = data.get(AnchorBlockEntity.DISGUISE);
        if (disguise == null) return data;
        return data.derive().with(DISGUISE_DATA, model(disguise).getModelData(level, pos, disguise, ModelData.EMPTY)).build();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType renderType) {
        BlockState disguise = data.get(AnchorBlockEntity.DISGUISE);
        if (disguise == null) return super.getQuads(state, side, random, data, renderType);
        return model(disguise).getQuads(disguise, side, random, inner(data), renderType);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        BlockState disguise = data.get(AnchorBlockEntity.DISGUISE);
        if (disguise == null) return super.getRenderTypes(state, random, data);
        return model(disguise).getRenderTypes(disguise, random, inner(data));
    }

    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType renderType) {
        BlockState disguise = data.get(AnchorBlockEntity.DISGUISE);
        if (disguise == null) return super.useAmbientOcclusion(state, data, renderType);
        return model(disguise).useAmbientOcclusion(disguise, inner(data), renderType);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        BlockState disguise = data.get(AnchorBlockEntity.DISGUISE);
        if (disguise == null) return super.getParticleIcon(data);
        return model(disguise).getParticleIcon(inner(data));
    }

    private static BakedModel model(BlockState disguise) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(disguise);
    }

    private static ModelData inner(ModelData data) {
        ModelData inner = data.get(DISGUISE_DATA);
        return inner == null ? ModelData.EMPTY : inner;
    }
}
