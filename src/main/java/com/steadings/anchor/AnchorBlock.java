package com.steadings.anchor;

import com.steadings.Steadings;
import com.steadings.event.LandmarkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.common.world.AuxiliaryLightManager;
import net.neoforged.neoforge.event.EventHooks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The block a creator puts in a template: losing it destroys the landmark. Minecraft calls onRemove for every change of a loaded
 * chunk's block (player, explosion, mob, command), so no block events and no scanning are needed. World generation does not call it.
 * onRemove does not say who did it, so the two removals that can name a player say so around it. Its block entity holds how it is
 * disguised.
 */
public final class AnchorBlock extends Block implements EntityBlock {
    private static final int FULL = 16;
    /** As a magma block's and a hay bale's. */
    private static final float BURN_DAMAGE = 1.0F;
    private static final float HAY_FALL_DAMAGE = 0.2F;
    /** Planks', for an anchor told to burn whose disguise would not. */
    private static final int PLANK_FLAMMABILITY = 20;
    private static final int PLANK_SPREAD_SPEED = 5;
    /** Sand's. */
    private static final int FALL_DELAY = 2;
    /** Powder snow's: how it slows, and what of it catches a fall of more than so many blocks. */
    private static final Vec3 STUCK = new Vec3(0.9, 1.5, 0.9);
    private static final float CUSHIONED_FALL = 2.5F;
    private static final VoxelShape CUSHION = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.9F, 1.0);
    /** What Minecraft gives a full block. */
    private static final float FULL_BLOCK_SHADE = 0.2F;
    private static final int PARTICLES = 4;
    /** One in this many of those calls plays the ambient sound, which makes it a few seconds apart. */
    private static final int AMBIENT_SOUND_CHANCE = 3;

    private final LandmarkEvents events;
    /** Disguises whose own particles and noises failed; only the client's thread asks. */
    private final Set<Block> silenced = new HashSet<>();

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
                // Saved data may name a block of a mod that has since been removed.
                .flatMap(id -> BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)))
                .map(Block::defaultBlockState)
                .or(anchor::disguise)
                .map(like -> like.getSoundType(level, pos, entity))
                .orElseGet(() -> super.getSoundType(state, level, pos, entity));
    }

    /** Mined like its settings say, else like its disguise, else like the plain anchor. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor) || anchor.settings().isEmpty()) {
            return super.getDestroyProgress(state, player, level, pos);
        }
        float hardness = anchor.settings().hardness()
                .orElseGet(() -> anchor.disguise().orElse(state).getDestroySpeed(level, pos));
        if (hardness == -1.0F) return 0.0F;
        BlockState mined = minedAs(anchor, state);
        int ticksPerHardness = EventHooks.doPlayerHarvestCheck(player, mined, level, pos) ? 30 : 100;
        return player.getDigSpeed(mined, pos) / hardness / ticksPerHardness;
    }

    /** Whether breaking it drops anything: the tool rules of what it is mined as. */
    @Override
    public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return super.canHarvestBlock(state, level, pos, player);
        return EventHooks.doPlayerHarvestCheck(player, minedAs(anchor, state), level, pos);
    }

    private static BlockState minedAs(AnchorBlockEntity anchor, BlockState plain) {
        return anchor.settings().tool().map(tool -> minedBy(tool, plain)).orElseGet(() -> anchor.disguise().orElse(plain));
    }

    /** The {@code drops} table, else what the disguise drops, else nothing. Never the anchor itself. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (!(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof AnchorBlockEntity anchor)) {
            return super.getDrops(state, params);
        }
        List<ItemStack> drops = new ArrayList<>(anchor.settings().drops().map(table -> fromTable(table, state, params))
                .orElseGet(() -> anchor.disguise().map(disguise -> disguiseDrops(disguise, params)).orElseGet(List::of)));
        drops.removeIf(stack -> stack.is(asItem()));
        return drops;
    }

    private static List<ItemStack> fromTable(String id, BlockState state, LootParams.Builder params) {
        LootParams context = params.withParameter(LootContextParams.BLOCK_STATE, state).create(LootContextParamSets.BLOCK);
        return context.getLevel().getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(id))).getRandomItems(context);
    }

    /** A modded block may expect to really be there, which would cost the drops and not the game. */
    private static List<ItemStack> disguiseDrops(BlockState disguise, LootParams.Builder params) {
        try {
            return disguise.getDrops(params);
        } catch (RuntimeException broken) {
            Steadings.LOG.warn("The drops of '{}' do not work for an anchor disguise", disguise, broken);
            return List.of();
        }
    }

    /** The experience an ore gives comes along with its drops. */
    @Override
    public int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos, BlockEntity blockEntity, Entity breaker, ItemStack tool) {
        if (!(blockEntity instanceof AnchorBlockEntity anchor) || anchor.settings().drops().isPresent()) return 0;
        return anchor.disguise().map(disguise -> {
            try {
                return disguise.getExpDrop(level, pos, blockEntity, breaker, tool);
            } catch (RuntimeException broken) {
                Steadings.LOG.warn("The experience of '{}' does not work for an anchor disguise", disguise, broken);
                return 0;
            }
        }).orElse(0);
    }

    /** A block of Minecraft's that the tool is for, so that speed, enchantments and effects count as they do there. */
    private static BlockState minedBy(AnchorTool tool, BlockState plain) {
        return switch (tool) {
            case NONE -> plain;
            case PICKAXE -> Blocks.STONE.defaultBlockState();
            case AXE -> Blocks.OAK_PLANKS.defaultBlockState();
            case SHOVEL -> Blocks.DIRT.defaultBlockState();
            case HOE -> Blocks.HAY_BLOCK.defaultBlockState();
        };
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) {
            return super.getExplosionResistance(state, level, pos, explosion);
        }
        return anchor.settings().blastResistance()
                .or(() -> anchor.disguise().map(disguise -> disguise.getExplosionResistance(level, pos, explosion)))
                .orElseGet(() -> super.getExplosionResistance(state, level, pos, explosion));
    }

    @Override
    public float getFriction(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return super.getFriction(state, level, pos, entity);
        return anchor.disguise().map(disguise -> disguise.getFriction(level, pos, entity))
                .orElseGet(() -> super.getFriction(state, level, pos, entity));
    }

    @Override
    public boolean hasDynamicLightEmission(BlockState state) {
        return true;
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        AuxiliaryLightManager lights = level.getAuxLightManager(pos);
        return lights == null ? 0 : lights.getLightAt(pos);
    }

    /** A full block, short of it only where it sinks or hurts. The outline and what it hides stay a full block's. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor) || anchor.settings().isEmpty()) return Shapes.block();
        if (anchor.settings().isQuicksand()) return quicksandShape(pos, context);
        AnchorInset inset = AnchorInset.of(anchor.settings(), anchor.disguise().map(disguise -> sinkOf(disguise, level, pos)).orElse(0));
        if (inset.top() >= FULL) return Shapes.empty();
        return box(inset.side(), 0, inset.side(), FULL - inset.side(), FULL - inset.top(), FULL - inset.side());
    }

    /** Powder snow's rules: nothing to stand on, except for what stands on powder snow and to catch a long fall. */
    private static VoxelShape quicksandShape(BlockPos pos, CollisionContext context) {
        Entity entity = context instanceof EntityCollisionContext of ? of.getEntity() : null;
        if (entity == null) return Shapes.empty();
        if (entity.fallDistance > CUSHIONED_FALL) return CUSHION;
        boolean walksOnIt = entity instanceof FallingBlockEntity || PowderSnowBlock.canEntityWalkOnPowderSnow(entity)
                && context.isAbove(Shapes.block(), pos, false) && !context.isDescending();
        return walksOnIt ? Shapes.block() : Shapes.empty();
    }

    private static boolean isQuicksand(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor && anchor.settings().isQuicksand();
    }

    /**
     * Slows as a soul sand disguise does. Minecraft asks a block for its speed without saying where it is, so the anchor cannot answer
     * there; it slows the entity itself at the same point of its movement.
     */
    private static void slow(AnchorBlockEntity anchor, Entity entity) {
        float factor = anchor.disguise().map(disguise -> disguise.getBlock().getSpeedFactor()).orElse(1.0F);
        if (factor == 1.0F || anchor.settings().isQuicksand()) return;
        if (entity instanceof LivingEntity living) {
            factor = Mth.lerp((float) living.getAttributeValue(Attributes.MOVEMENT_EFFICIENCY), factor, 1.0F);
        }
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(factor, 1.0, factor));
    }

    /** Climbed out of by jumping, as powder snow is in leather boots. */
    @Override
    public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return isQuicksand(level, pos) || super.isLadder(state, level, pos, entity);
    }

    /** So that sneaking does not hold one still in it, as it would on a ladder. */
    @Override
    public boolean isScaffolding(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return isQuicksand(level, pos) || super.isScaffolding(state, level, pos, entity);
    }

    /** Covers the eyes of whoever is under it with the disguise, without suffocating them. */
    public static boolean blocksView(BlockState state, BlockGetter level, BlockPos pos) {
        return isQuicksand(level, pos) || state.blocksMotion() && state.isCollisionShapeFullBlock(level, pos);
    }

    private static int sinkOf(BlockState disguise, BlockGetter level, BlockPos pos) {
        VoxelShape shape = disguise.getCollisionShape(level, pos);
        return shape.isEmpty() ? 0 : Math.max(0, (int) Math.round((1.0 - shape.max(Direction.Axis.Y)) * FULL));
    }

    /** Shaded like the full block it is drawn as, whatever its collision box. */
    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return FULL_BLOCK_SHADE;
    }

    /** Hurts as a cactus does: living things only, no more often than any damage, and armour counts. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return;
        // A player's movement is worked out on the client, so this is not for the server alone.
        if (anchor.settings().isQuicksand() && (!(entity instanceof LivingEntity) || entity.getInBlockState().is(this))) {
            entity.makeStuckInBlock(state, STUCK);
        }
        // Sunk into it, as into soul sand, it is the block one is in.
        if (entity.blockPosition().equals(pos)) slow(anchor, entity);
        if (level.isClientSide || !(entity instanceof LivingEntity)) return;
        anchor.settings().contactDamage().filter(damage -> damage > 0.0F)
                .ifPresent(damage -> ContactHurt.hurt((LivingEntity) entity, damage, anchor.settings().contact()));
    }

    /**
     * Whether it is drawn at full brightness, as a magma block is. Drawing a face asks about the space in front of it, with the anchor's
     * state, so the anchors beside that space count too.
     */
    public static boolean drawnFullBright(BlockState state, BlockGetter level, BlockPos pos) {
        if (glowsAt(level, pos)) return true;
        if (level.getBlockState(pos).is(state.getBlock())) return false;
        for (Direction side : Direction.values()) {
            if (glowsAt(level, pos.relative(side))) return true;
        }
        return false;
    }

    private static boolean glowsAt(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor
                && anchor.disguise().filter(disguise -> disguise.emissiveRendering(level, pos)).isPresent();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        level.scheduleTick(pos, this, FALL_DELAY);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean movedByPiston) {
        level.scheduleTick(pos, this, FALL_DELAY);
    }

    /** A sand or gravel disguise falls, and concrete powder next to water sets. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return;
        anchor.disguise().flatMap(disguise -> DisguiseFall.set(disguise, level, pos)).ifPresent(anchor::change);
        if (anchor.disguise().filter(DisguiseFall::falls).isEmpty()) return;
        BlockPos below = pos.below();
        if (below.getY() < level.getMinBuildHeight() || !FallingBlock.isFree(level.getBlockState(below))) return;
        fall(state, level, pos, below, anchor);
    }

    /**
     * Moves the anchor down without ever being gone: the landmark is told first, the new anchor is placed, and only then is the old
     * one removed.
     */
    private void fall(BlockState state, ServerLevel level, BlockPos pos, BlockPos below, AnchorBlockEntity anchor) {
        CompoundTag data = anchor.saveCustomOnly(level.registryAccess());
        events.anchorMoved(level, pos, below);
        if (!level.setBlock(below, state, UPDATE_ALL)
                || !(level.getBlockEntity(below) instanceof AnchorBlockEntity moved)) {
            events.anchorMoved(level, below, pos);
            if (level.getBlockState(below).is(this)) level.removeBlock(below, false);
            return;
        }
        moved.loadCustomOnly(data, level.registryAccess());
        moved.setChanged();
        level.sendBlockUpdated(below, state, state, UPDATE_CLIENTS);
        level.removeBlock(pos, false);
    }

    /** Turns the disguise into what its block would have become, never the anchor itself. */
    private static void change(Level level, BlockPos pos, Function<BlockState, Optional<BlockState>> rule) {
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return;
        anchor.disguise().flatMap(rule).ifPresent(anchor::change);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        change(level, pos, disguise -> DisguiseChanges.overTime(disguise, level, pos, random));
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        change(level, pos, DisguiseChanges::touched);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        change(level, pos, DisguiseChanges::touched);
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** What a burning disguise does: it hurts whatever walks on it, unless it sneaks. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!entity.isSteppingCarefully()) change(level, pos, DisguiseChanges::touched);
        // On top of it, as with "sink": 0, it is the block under one's feet.
        if (!entity.blockPosition().equals(pos) && level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor) slow(anchor, entity);
        if (entity instanceof LivingEntity && !entity.isSteppingCarefully() && hazard(level, pos) == AnchorHazard.BURN) {
            entity.hurt(level.damageSources().hotFloor(), BURN_DAMAGE);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        if (isQuicksand(level, pos)) return;
        if (level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor
                && anchor.disguise().filter(DisguiseBehaviour::cushionsFalls).isPresent()) {
            entity.causeFallDamage(distance, HAY_FALL_DAMAGE, level.damageSources().fall());
            return;
        }
        super.fallOn(level, state, pos, entity, distance);
    }

    /** Mobs keep off what hurts. */
    @Override
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, Mob mob) {
        if (isQuicksand(level, pos)) return PathType.POWDER_SNOW;
        return switch (hazard(level, pos)) {
            case BURN -> PathType.DAMAGE_FIRE;
            case CONTACT -> PathType.DAMAGE_OTHER;
            case NONE -> super.getBlockPathType(state, level, pos, mob);
        };
    }

    @Override
    public PathType getAdjacentBlockPathType(BlockState state, BlockGetter level, BlockPos pos, Mob mob, PathType original) {
        return switch (hazard(level, pos)) {
            case BURN -> PathType.DANGER_FIRE;
            case CONTACT -> PathType.DANGER_OTHER;
            case NONE -> super.getAdjacentBlockPathType(state, level, pos, mob, original);
        };
    }

    private static AnchorHazard hazard(BlockGetter level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return AnchorHazard.NONE;
        return anchor.settings().hazard(anchor.disguise().filter(DisguiseBehaviour::burns).isPresent());
    }

    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, BlockState plant) {
        if (level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor && anchor.disguise()
                .filter(disguise -> DisguiseBehaviour.sustains(disguise, plant, level, pos, facing)).isPresent()) {
            return TriState.TRUE;
        }
        return super.canSustainPlant(state, level, pos, facing, plant);
    }

    /** A tree turns what it grows on into dirt, which would destroy the landmark, so the anchor says it has seen to that itself. */
    @Override
    public boolean onTreeGrow(BlockState state, LevelReader level, BiConsumer<BlockPos, BlockState> place, RandomSource random,
                              BlockPos pos, TreeConfiguration config) {
        return true;
    }

    /** How readily fire burns it away, which destroys the landmark like any removal. */
    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return super.getFlammability(state, level, pos, side);
        return anchor.settings().fire(anchor.disguise().map(disguise -> disguise.getFlammability(level, pos, side)).orElse(0),
                PLANK_FLAMMABILITY);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return super.getFireSpreadSpeed(state, level, pos, side);
        return anchor.settings().fire(anchor.disguise().map(disguise -> disguise.getFireSpreadSpeed(level, pos, side)).orElse(0),
                PLANK_SPREAD_SPEED);
    }

    /** Whether fire on it burns for ever, as on netherrack. */
    @Override
    public boolean isFireSource(BlockState state, LevelReader level, BlockPos pos, Direction side) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return super.isFireSource(state, level, pos, side);
        return anchor.disguise().map(disguise -> disguise.isFireSource(level, pos, side))
                .orElseGet(() -> super.isFireSource(state, level, pos, side));
    }

    @Override
    public boolean ignitedByLava(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return super.ignitedByLava(state, level, pos, side);
        return anchor.settings().flammable()
                .orElseGet(() -> anchor.disguise().map(disguise -> disguise.ignitedByLava(level, pos, side)).orElse(false));
    }

    /** Minecraft calls this on clients only, now and then, for blocks near the player. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor)) return;
        if (anchor.settings().keepsOwnAmbience()) anchor.disguise().ifPresent(disguise -> ambience(disguise, level, pos, random));
        anchor.settings().particle().ifPresent(id -> particles(level, pos, random, id));
        anchor.settings().ambientSound().ifPresent(id -> {
            if (random.nextInt(AMBIENT_SOUND_CHANCE) != 0) return;
            level.playLocalSound(pos, SoundEvent.createVariableRangeEvent(ResourceLocation.parse(id)), SoundSource.BLOCKS,
                    1.0F, 1.0F, false);
        });
    }

    /** The disguise's own particles and noises. A modded block may expect to really be there; it is then not asked again. */
    private void ambience(BlockState disguise, Level level, BlockPos pos, RandomSource random) {
        Block block = disguise.getBlock();
        if (silenced.contains(block)) return;
        try {
            block.animateTick(disguise, level, pos, random);
        } catch (RuntimeException broken) {
            silenced.add(block);
            Steadings.LOG.warn("The particles and noises of '{}' do not work for an anchor disguise", disguise, broken);
        }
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
        if (level instanceof ServerLevel server && !newState.is(this)) {
            events.anchorLost(server, pos);
            AuxiliaryLightManager lights = server.getAuxLightManager(pos);
            if (lights != null) lights.removeLightAt(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
