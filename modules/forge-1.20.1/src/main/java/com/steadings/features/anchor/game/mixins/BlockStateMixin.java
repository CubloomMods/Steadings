package com.steadings.features.anchor.game.mixins;

import static com.steadings.core.constants.Constants.Anchor.PLANK_FLAMMABILITY;
import static com.steadings.core.constants.Constants.Anchor.PLANK_SPREAD_SPEED;

import com.steadings.features.anchor.AnchorSlice;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.game.calculators.MiningCalculator;
import com.steadings.features.anchor.game.services.RealAnchorService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.extensions.IForgeBlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * What NeoForge asks a block state by position, answered for a real anchor by its landmark: fire,
 * mining, explosions and sounds.
 */
@Mixin(BlockState.class)
public abstract class BlockStateMixin implements IForgeBlockState {
    /** The flammability of an anchor that is told to burn or not to. */
    @Override
    public int getFlammability(BlockGetter level, BlockPos pos, Direction side) {
        BlockState state = (BlockState) (Object) this;
        int own = state.getBlock().getFlammability(state, level, pos, side);
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor == null ? own : anchor.fire(own, PLANK_FLAMMABILITY);
    }

    /** The fire spread speed of an anchor that is told to burn or not to. */
    @Override
    public int getFireSpreadSpeed(BlockGetter level, BlockPos pos, Direction side) {
        BlockState state = (BlockState) (Object) this;
        int own = state.getBlock().getFireSpreadSpeed(state, level, pos, side);
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor == null ? own : anchor.fire(own, PLANK_SPREAD_SPEED);
    }

    /** Asked apart, since some blocks answer this without their numbers. */
    @Override
    public boolean isFlammable(BlockGetter level, BlockPos pos, Direction side) {
        BlockState state = (BlockState) (Object) this;
        boolean own = state.getBlock().isFlammable(state, level, pos, side);
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor == null ? own : anchor.flammable().orElse(own);
    }

    /** Whether lava may set the anchor alight. */

    /** With a written tool, its rules decide whether breaking it drops anything. */
    @Override
    public boolean canHarvestBlock(BlockGetter level, BlockPos pos, Player player) {
        BlockState state = (BlockState) (Object) this;
        boolean own = state.getBlock().canHarvestBlock(state, level, pos, player);
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        if (anchor == null || anchor.tool().isEmpty()) return own;
        BlockState mined =
                MiningCalculator.minedAs(
                        anchor, state, AnchorSlice.ANCHOR.get().defaultBlockState());
        return ForgeHooks.isCorrectToolForDrops(mined, player);
    }

    /** The blast resistance the anchor asks for. */
    @Override
    public float getExplosionResistance(BlockGetter level, BlockPos pos, Explosion explosion) {
        BlockState state = (BlockState) (Object) this;
        float own = state.getBlock().getExplosionResistance(state, level, pos, explosion);
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor == null ? own : anchor.blastResistance().orElse(own);
    }

    /** The sounds of the block the anchor borrows them from. */
    @Override
    public SoundType getSoundType(LevelReader level, BlockPos pos, Entity entity) {
        BlockState state = (BlockState) (Object) this;
        SoundType own = state.getBlock().getSoundType(state, level, pos, entity);
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        if (anchor == null || anchor.soundsLike().isEmpty()) return own;
        return BuiltInRegistries.BLOCK
                .getOptional(ResourceLocation.parse(anchor.soundsLike().get()))
                .map(block -> block.defaultBlockState().getSoundType())
                .orElse(own);
    }
}
