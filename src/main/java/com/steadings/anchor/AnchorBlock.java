package com.steadings.anchor;

import com.steadings.event.LandmarkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * The block a creator puts in a template: losing it destroys the landmark. Minecraft calls onRemove for every change of a loaded
 * chunk's block (player, explosion, mob, command), so no block events and no scanning are needed. World generation does not call it.
 * onRemove does not say who did it, so the two removals that can name a player say so around it. Its block entity holds how it is
 * disguised.
 */
public final class AnchorBlock extends Block implements EntityBlock {
    private static final int PARTICLES = 4;
    /** One in this many of those calls plays the ambient sound, which makes it a few seconds apart. */
    private static final int AMBIENT_SOUND_CHANCE = 3;

    private final LandmarkEvents events;

    public AnchorBlock(Properties properties, LandmarkEvents events) {
        super(properties);
        this.events = events;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AnchorBlockEntity(pos, state);
    }

    /** Sounds like {@code soundsLike}, else like its disguise. */
    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return super.getSoundType(state, level, pos, entity);
        return anchor.settings().soundsLike()
                .map(id -> BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState())
                .or(anchor::disguise)
                .map(like -> like.getSoundType(level, pos, entity))
                .orElseGet(() -> super.getSoundType(state, level, pos, entity));
    }

    /** Minecraft calls this on clients only, now and then, for blocks near the player. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return;
        anchor.settings().particle().ifPresent(id -> particles(level, pos, random, id));
        anchor.settings().ambientSound().ifPresent(id -> {
            if (random.nextInt(AMBIENT_SOUND_CHANCE) != 0) return;
            level.playLocalSound(pos, SoundEvent.createVariableRangeEvent(ResourceLocation.parse(id)), SoundSource.BLOCKS,
                    1.0F, 1.0F, false);
        });
    }

    /** Just outside its faces, since a particle inside a full block is not seen. */
    private static void particles(Level level, BlockPos pos, RandomSource random, String id) {
        if (!(BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.parse(id)) instanceof SimpleParticleType particle)) return;
        for (int i = 0; i < PARTICLES; i++) {
            Direction face = Direction.getRandom(random);
            level.addParticle(particle, coordinate(pos.getX(), face.getStepX(), random),
                    coordinate(pos.getY(), face.getStepY(), random), coordinate(pos.getZ(), face.getStepZ(), random), 0, 0, 0);
        }
    }

    private static double coordinate(int block, int step, RandomSource random) {
        return block + (step == 0 ? random.nextDouble() : 0.5 + step * 0.6);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        if (!(level instanceof ServerLevel server)) return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        return events.removingAnchor(server, pos, player,
                () -> super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid));
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (!(level instanceof ServerLevel server)) {
            super.onBlockExploded(state, level, pos, explosion);
            return;
        }
        events.removingAnchor(server, pos, explosion.getIndirectSourceEntity(), () -> {
            super.onBlockExploded(state, level, pos, explosion);
            return null;
        });
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel server && !newState.is(this)) events.anchorLost(server, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
