package com.steadings.features.anchor.game.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.steadings.features.anchor.AnchorSlice;
import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.game.calculators.MiningCalculator;
import com.steadings.features.anchor.game.handlers.QuicksandHandler;
import com.steadings.features.anchor.game.services.RealAnchorService;
import com.steadings.features.anchor.game.services.RealDropsService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives a real anchor's block the shape and behaviour its landmark asks for. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
    /** Lets an entity sink into an anchor that says so. */
    @ModifyReturnValue(
            method =
                    "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
                            + "Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("RETURN"))
    private VoxelShape steadings$giveWay(
            VoxelShape shape, BlockGetter getter, BlockPos pos, CollisionContext context) {
        if (!RealAnchorService.anywhere()) return shape;
        Entity entity = context instanceof EntityCollisionContext of ? of.getEntity() : null;
        Level level =
                entity != null ? entity.level() : getter instanceof Level world ? world : null;
        if (level == null) return shape;
        if (QuicksandHandler.at(level, pos)) return QuicksandHandler.shape(pos, context, entity);
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        if (anchor == null || anchor.sink().isEmpty() || shape.isEmpty()) return shape;
        int sink = anchor.sink().get();
        return sink >= 16
                ? Shapes.empty()
                : Shapes.box(0.0, 0.0, 0.0, 1.0, (16 - sink) / 16.0, 1.0);
    }

    /** Nobody suffocates in it, and is not pushed out of it either. */
    @ModifyReturnValue(method = "isSuffocating", at = @At("RETURN"))
    private boolean steadings$breathe(boolean suffocating, BlockGetter getter, BlockPos pos) {
        if (!suffocating || !RealAnchorService.anywhere() || !(getter instanceof Level level))
            return suffocating;
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor == null || !anchor.isQuicksand() && anchor.sink().orElse(0) == 0;
    }

    /** Eyes under it see only the block, darkly. */
    @ModifyReturnValue(method = "isViewBlocking", at = @At("RETURN"))
    private boolean steadings$blind(boolean blocking, BlockGetter getter, BlockPos pos) {
        return blocking
                || QuicksandHandler.anywhere()
                        && getter instanceof Level level
                        && QuicksandHandler.at(level, pos);
    }

    /** A written hardness or tool changes how long it takes, by the same sum as Minecraft's. */
    @ModifyReturnValue(method = "getDestroyProgress", at = @At("RETURN"))
    private float steadings$mine(float own, Player player, BlockGetter getter, BlockPos pos) {
        AnchorSettingsEntity anchor = RealAnchorService.at(getter, pos);
        if (anchor == null || anchor.hardness().isEmpty() && anchor.tool().isEmpty()) return own;
        BlockState state = (BlockState) (Object) this;
        return MiningCalculator.progress(
                anchor,
                state,
                AnchorSlice.ANCHOR.get().defaultBlockState(),
                state.getDestroySpeed(getter, pos),
                player,
                getter,
                pos);
    }

    /** Catches an entity that is inside a quicksand anchor. */
    @Inject(method = "entityInside", at = @At("HEAD"))
    private void steadings$catch(Level level, BlockPos pos, Entity entity, CallbackInfo callback) {
        if (QuicksandHandler.anywhere() && QuicksandHandler.at(level, pos))
            QuicksandHandler.catchIn(level, pos, entity);
    }

    /** An anchor with drops of its own gives no experience either. */
    @Inject(method = "spawnAfterBreak", at = @At("HEAD"), cancellable = true)
    private void steadings$noExperience(
            ServerLevel level,
            BlockPos pos,
            ItemStack tool,
            boolean dropExperience,
            CallbackInfo callback) {
        if (RealDropsService.replaces(level, pos)) callback.cancel();
    }
}
