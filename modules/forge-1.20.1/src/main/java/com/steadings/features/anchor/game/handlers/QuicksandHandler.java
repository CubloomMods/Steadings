package com.steadings.features.anchor.game.handlers;

import static com.steadings.core.constants.Constants.Quicksand.CUSHIONED_FALL;
import static com.steadings.core.constants.Constants.Quicksand.CUSHION_HEIGHT;
import static com.steadings.core.constants.Constants.Quicksand.STUCK_SIDEWAYS;
import static com.steadings.core.constants.Constants.Quicksand.STUCK_UPWARDS;

import com.steadings.features.anchor.domain.entities.AnchorSettingsEntity;
import com.steadings.features.anchor.game.services.RealAnchorService;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/** Powder snow's rules, for an anchor that swallows: mixins put them on the block. */
public final class QuicksandHandler {

    /** No instances: only static members. */
    private QuicksandHandler() {}

    /** What catches a long fall. */
    private static final VoxelShape CUSHION = Shapes.box(0.0, 0.0, 0.0, 1.0, CUSHION_HEIGHT, 1.0);

    /** How fast something caught moves, as a share of its speed on each axis. */
    private static final Vec3 STUCK_SPEED = new Vec3(STUCK_SIDEWAYS, STUCK_UPWARDS, STUCK_SIDEWAYS);

    /** Whether a real anchor that is quicksand stands here. */
    public static boolean at(Level level, BlockPos pos) {
        AnchorSettingsEntity anchor = RealAnchorService.at(level, pos);
        return anchor != null && anchor.isQuicksand();
    }

    /** Whether there is any real anchor at all, so that the mixins can skip their work. */
    public static boolean anywhere() {
        return RealAnchorService.anywhere();
    }

    /** Whether something is down in one. */
    public static boolean holds(Entity entity) {
        return anywhere() && at(entity.level(), entity.blockPosition());
    }

    /** Nothing to stand on, except for what stands on powder snow and to catch a long fall. */
    public static VoxelShape shape(BlockPos pos, CollisionContext context, Entity entity) {
        if (entity == null) return Shapes.empty();
        if (entity.fallDistance > CUSHIONED_FALL) return CUSHION;
        boolean walksOnIt =
                entity instanceof FallingBlockEntity
                        || PowderSnowBlock.canEntityWalkOnPowderSnow(entity)
                                && context.isAbove(Shapes.block(), pos, false)
                                && !context.isDescending();
        return walksOnIt ? Shapes.block() : Shapes.empty();
    }

    /** Powder snow takes no fall damage, and the block under a real one would give it. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener((LivingFallEvent event) -> {
            if (anywhere()
                    && (holds(event.getEntity())
                            || at(event.getEntity().level(), event.getEntity().getOnPos()))) {
                event.setCanceled(true);
            }
        });
    }

    /**
     * Slows whatever is inside it, as powder snow does: a living thing only by the block it is in.
     */
    public static void catchIn(Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof LivingEntity) || entity.blockPosition().equals(pos)) {
            entity.makeStuckInBlock(level.getBlockState(pos), STUCK_SPEED);
        }
    }
}
