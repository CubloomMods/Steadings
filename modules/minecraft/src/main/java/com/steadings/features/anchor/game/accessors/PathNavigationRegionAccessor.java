package com.steadings.features.anchor.game.accessors;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The world a mob's path is being looked for in. */
@Mixin(PathNavigationRegion.class)
public interface PathNavigationRegionAccessor {
    /** The world a path finder's region belongs to. */
    @Accessor("level")
    Level steadings$level();
}
