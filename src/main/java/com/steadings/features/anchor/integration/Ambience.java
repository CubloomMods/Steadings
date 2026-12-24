package com.steadings.features.anchor.integration;

import com.steadings.features.anchor.domain.AnchorSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * A landmark's written particle and ambient sound, shown around its anchor now and then on a
 * client.
 */
public final class Ambience {
    private static final int PARTICLES = 4;

    /** One in this many times plays the ambient sound, which makes it a few seconds apart. */
    private static final int SOUND_CHANCE = 3;

    private Ambience() {}

    public static void show(
            Level level, BlockPos pos, RandomSource random, AnchorSettings settings) {
        settings.particle().ifPresent(id -> particles(level, pos, random, id));
        settings.ambientSound()
                .ifPresent(id -> {
                    if (random.nextInt(SOUND_CHANCE) != 0) return;
                    level.playLocalSound(
                            pos,
                            SoundEvent.createVariableRangeEvent(ResourceLocation.parse(id)),
                            SoundSource.BLOCKS,
                            1.0F,
                            1.0F,
                            false);
                });
    }

    /** Just outside its faces, since a particle inside a full block is not seen. */
    private static void particles(Level level, BlockPos pos, RandomSource random, String id) {
        if (!(BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.parse(id))
                instanceof SimpleParticleType particle)) return;
        for (int i = 0; i < PARTICLES; i++) {
            Direction face = Direction.getRandom(random);
            level.addParticle(
                    particle,
                    coordinate(pos.getX(), face.getStepX(), random),
                    coordinate(pos.getY(), face.getStepY(), random),
                    coordinate(pos.getZ(), face.getStepZ(), random),
                    0,
                    0,
                    0);
        }
    }

    private static double coordinate(int block, int step, RandomSource random) {
        return block + (step == 0 ? random.nextDouble() : 0.5 + step * 0.6);
    }
}
