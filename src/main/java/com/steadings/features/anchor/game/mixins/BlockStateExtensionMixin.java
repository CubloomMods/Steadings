package com.steadings.features.anchor.game.mixins;

import static com.steadings.core.constants.Constants.Anchor.PLANK_FLAMMABILITY;
import static com.steadings.core.constants.Constants.Anchor.PLANK_SPREAD_SPEED;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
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
import net.neoforged.neoforge.common.extensions.IBlockStateExtension;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * What NeoForge asks a block state by position, answered for a real anchor by its landmark: fire,
 * mining, explosions and sounds.
 */
@Mixin(IBlockStateExtension.class)
public interface BlockStateExtensionMixin {
    /** The flammability of an anchor that is told to burn or not to. */
    @ModifyReturnValue(method = "getFlammability", at = @At("RETURN"))
    private int steadings$flammability(int own, BlockGetter level, BlockPos pos, Direction side) {
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor == null ? own : anchor.fire(own, PLANK_FLAMMABILITY);
    }

    /** The fire spread speed of an anchor that is told to burn or not to. */
    @ModifyReturnValue(method = "getFireSpreadSpeed", at = @At("RETURN"))
    private int steadings$spread(int own, BlockGetter level, BlockPos pos, Direction side) {
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor == null ? own : anchor.fire(own, PLANK_SPREAD_SPEED);
    }

    /** Asked apart, since some blocks answer this without their numbers. */
    @ModifyReturnValue(method = "isFlammable", at = @At("RETURN"))
    private boolean steadings$flammable(
            boolean own, BlockGetter level, BlockPos pos, Direction side) {
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor == null ? own : anchor.flammable().orElse(own);
    }

    /** Whether lava may set the anchor alight. */
    @ModifyReturnValue(method = "ignitedByLava", at = @At("RETURN"))
    private boolean steadings$lava(boolean own, BlockGetter level, BlockPos pos, Direction side) {
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor == null ? own : anchor.flammable().orElse(own);
    }

    /** With a written tool, its rules decide whether breaking it drops anything. */
    @ModifyReturnValue(method = "canHarvestBlock", at = @At("RETURN"))
    private boolean steadings$harvest(boolean own, BlockGetter level, BlockPos pos, Player player) {
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        if (anchor == null || anchor.tool().isEmpty()) return own;
        BlockState mined =
                MiningCalculator.minedAs(
                        anchor, (BlockState) this, AnchorSlice.ANCHOR.get().defaultBlockState());
        return EventHooks.doPlayerHarvestCheck(player, mined, level, pos);
    }

    /** The blast resistance the anchor asks for. */
    @ModifyReturnValue(method = "getExplosionResistance", at = @At("RETURN"))
    private float steadings$blast(float own, BlockGetter level, BlockPos pos, Explosion explosion) {
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor == null ? own : anchor.blastResistance().orElse(own);
    }

    /** The sounds of the block the anchor borrows them from. */
    @ModifyReturnValue(method = "getSoundType", at = @At("RETURN"))
    private SoundType steadings$sound(
            SoundType own, LevelReader level, BlockPos pos, Entity entity) {
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        if (anchor == null || anchor.soundsLike().isEmpty()) return own;
        return BuiltInRegistries.BLOCK
                .getOptional(ResourceLocation.parse(anchor.soundsLike().get()))
                .map(block -> block.defaultBlockState().getSoundType())
                .orElse(own);
    }
}
