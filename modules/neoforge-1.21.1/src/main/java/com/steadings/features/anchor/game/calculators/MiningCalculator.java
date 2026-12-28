package com.steadings.features.anchor.game.calculators;

import static com.steadings.core.constants.Constants.Anchor.UNBREAKABLE;

import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;

/** How a landmark's {@code hardness} and {@code tool} change the mining of its anchor. */
public final class MiningCalculator {

    /** No instances: only static members. */
    private MiningCalculator() {}

    /**
     * The block it is mined as, so that tool speed, enchantments and effects count as for that one.
     * {@code own} is the block it is; {@code bare}, a block no tool is for, is for {@code "tool":
     * "none"}.
     */
    public static BlockState minedAs(
            AnchorSettingsEntity settings, BlockState own, BlockState bare) {
        return settings.tool()
                .map(tool ->
                        switch (tool) {
                            case NONE -> bare;
                            case PICKAXE -> Blocks.STONE.defaultBlockState();
                            case AXE -> Blocks.OAK_PLANKS.defaultBlockState();
                            case SHOVEL -> Blocks.DIRT.defaultBlockState();
                            case HOE -> Blocks.HAY_BLOCK.defaultBlockState();
                        })
                .orElse(own);
    }

    /** The share of the block one tick of mining takes off, by Minecraft's own sum. */
    public static float progress(
            AnchorSettingsEntity settings,
            BlockState own,
            BlockState bare,
            float ownHardness,
            Player player,
            BlockGetter level,
            BlockPos pos) {
        float hardness = settings.hardness().orElse(ownHardness);
        if (hardness == UNBREAKABLE) return 0.0F;
        BlockState mined = minedAs(settings, own, bare);
        int ticksPerHardness =
                EventHooks.doPlayerHarvestCheck(player, mined, level, pos) ? 30 : 100;
        return player.getDigSpeed(mined, pos) / hardness / ticksPerHardness;
    }
}
