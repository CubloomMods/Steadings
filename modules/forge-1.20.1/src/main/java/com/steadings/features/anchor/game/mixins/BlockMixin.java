package com.steadings.features.anchor.game.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.steadings.features.anchor.game.services.RealDropsService;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Gives a mined anchor its own loot table's drops. */
@Mixin(Block.class)
public abstract class BlockMixin {
    /** Replaces the drops where an anchor with a table of its own is. */
    @ModifyReturnValue(
            method =
                    "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;"
                            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;"
                            + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;",
            at = @At("RETURN"))
    private static List<ItemStack> steadings$anchorDrops(
            List<ItemStack> drops,
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            BlockEntity blockEntity,
            Entity breaker,
            ItemStack tool) {
        return RealDropsService.spoils(level, pos, state, tool, breaker).orElse(drops);
    }
}
