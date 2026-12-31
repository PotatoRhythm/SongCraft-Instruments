package com.stump.songcraft_instruments.block.partial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * An instrument made of several blocks. Each of them can hold water, so the instrument can be placed underwater
 * (and isn't washed away by flowing water or lava).
 */
public abstract class MultiblockInstrumentBlock extends AbstractInstrumentBlock implements SimpleWaterloggedBlock {

    public enum Part implements StringRepresentable {
        CONTROLLER,
        DUMMY;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** How long a part left without its controller waits before it is removed, in ticks. Leaves time for one being placed. */
    private static final int ORPHAN_DELAY = 20;

    // prevent double break recursion
    private static final Set<BlockPos> ACTIVE_BREAKS = new HashSet<>();


    protected abstract BlockPos[] getLayoutOffsets();
    protected abstract BlockState dummyState(BlockState controllerState);
    protected abstract Item getDropItem();

    public MultiblockInstrumentBlock(Properties props) {
        super(props);

        registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, Part.CONTROLLER)
                .setValue(WATERLOGGED, false));
    }
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, WATERLOGGED);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED))
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));

        // Its controller may have been moved away without it (by Create, for one)
        if (!level.isClientSide() && isOrphan(level, pos, state))
            level.scheduleTick(pos, this, ORPHAN_DELAY);

        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /**
     * Removes a part still without its controller, as it can't be seen, but would be in the way
     */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isOrphan(level, pos, state))
            level.setBlock(pos, level.getFluidState(pos).createLegacyBlock(), 3);
    }

    /**
     * @return Whether the part has no controller. False if that can't be told, for the chunks around not being loaded
     */
    private boolean isOrphan(LevelAccessor level, BlockPos pos, BlockState state) {
        return level.hasChunksAt(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)) && findController(level, pos, state) == null;
    }


    // Keep the parts together, and facing the right way, when structures are rotated or mirrored
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    /**
     * An instrument with its controller at one end would have it at the other once mirrored,
     * so it is turned around instead for its parts to still fit together
     */
    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE)
            return state;

        final BlockState mirrored = state.rotate(mirror.getRotation(state.getValue(FACING)));
        return isLayoutSymmetric() ? mirrored : mirrored.rotate(Rotation.CLOCKWISE_180);
    }
    private boolean isLayoutSymmetric() {
        final List<BlockPos> layout = List.of(getLayoutOffsets());
        return layout.stream().allMatch((local) -> layout.contains(new BlockPos(-local.getX(), local.getY(), local.getZ())));
    }

    /**
     * @return Whether the given position holds water for a part placed there to keep
     */
    private static boolean isWater(Level level, BlockPos pos) {
        return level.getFluidState(pos).getType() == Fluids.WATER;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();

        BlockState state = defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(PART, Part.CONTROLLER)
                .setValue(WATERLOGGED, isWater(level, pos));

        Direction facing = state.getValue(FACING);

        // Check all required positions BEFORE placing anything
        for (BlockPos local : getLayoutOffsets()) {
            BlockPos target = pos.offset(rotate(facing, local));

            // Parts above the top of the world would be missing
            if (level.isOutsideBuildHeight(target) || !level.getBlockState(target).canBeReplaced(ctx)) {
                return null; // cancel placement
            }
        }

        return state;
    }
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            LivingEntity placer, ItemStack stack) {

        if (state.getValue(PART) != Part.CONTROLLER) return;

        Direction facing = state.getValue(FACING);

        // place dummy blocks
        for (BlockPos local : getLayoutOffsets()) {
            BlockPos target = pos.offset(rotate(facing, local));

            level.setBlock(target, dummyState(state).setValue(WATERLOGGED, isWater(level, target)), 3);
        }

        BlockEntity be = level.getBlockEntity(pos);

        if (be instanceof InstrumentBlockEntity instrument) {
            CompoundTag tag = stack.getTag();

            if (tag != null && tag.contains("DyeColor")) {
                instrument.setDyeColor(tag.getInt("DyeColor"));
            }
            if (stack.hasCustomHoverName())
                instrument.setCustomName(stack.getHoverName());
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {

        BlockPos controllerPos = getController(level, pos);
        return onControllerUse(level.getBlockState(controllerPos), level, controllerPos, player, hand, hit);
    }

    protected InteractionResult onControllerUse(BlockState state, Level level, BlockPos controllerPos,
                                                Player player, InteractionHand hand, BlockHitResult hit) {

        InteractionResult dyeResult =
                tryApplyDye(level, controllerPos, player, hand);

        if (dyeResult != null)
            return dyeResult;

        return super.use(state, level, controllerPos, player, hand, hit);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        breakMultiblock(level, pos, state, player);
        super.playerWillDestroy(level, pos, state, player);
    }

    private void breakMultiblock(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos controller = findController(level, pos, state);
        if (controller == null) return;

        if (!ACTIVE_BREAKS.add(controller)) return;

        try {
            // drop item once
            if (player != null && !player.isCreative() && !level.isClientSide)
                dropInstrument(level, controller);

            removeParts(level, controller, state.getValue(FACING), null);
        } finally {
            ACTIVE_BREAKS.remove(controller);
        }
    }

    /**
     * When a part is removed other than by a player (an explosion, a command or another mod),
     * the rest of the instrument goes with it, so no half instrument is left behind.
     * The instrument drops once: by its loot table if the controller itself was destroyed, or here otherwise.
     * Something moving the instrument (Create, for one) takes the parts away one by one, and places them again elsewhere.
     */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !movedByPiston && !state.is(newState.getBlock()))
            breakRestOfMultiblock(level, pos, state);

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    private void breakRestOfMultiblock(Level level, BlockPos removedPos, BlockState removedState) {
        final BlockPos controller = findController(level, removedPos, removedState);
        // The controller went first, and is taking the rest along
        if (controller == null) return;

        // Already being broken as a whole
        if (!ACTIVE_BREAKS.add(controller)) return;

        try {
            final boolean controllerStands = !controller.equals(removedPos);

            if (controllerStands && level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS))
                dropInstrument(level, controller);

            removeParts(level, controller, removedState.getValue(FACING), removedPos);
        } finally {
            ACTIVE_BREAKS.remove(controller);
        }
    }

    /**
     * Pops the instrument's item, keeping its dye and name, at the controller
     */
    private void dropInstrument(Level level, BlockPos controller) {
        ItemStack stack = new ItemStack(getDropItem());

        BlockEntity be = level.getBlockEntity(controller);

        if (be instanceof InstrumentBlockEntity instrument) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putInt("DyeColor", instrument.getDyeColor());
            if (instrument.hasCustomName())
                stack.setHoverName(instrument.getCustomName());
        }

        Block.popResource(level, controller, stack);
    }

    /**
     * Removes the parts of the instrument (but not other instruments' parts), leaving the water they held
     * @param skip A position not to touch, as it is already being removed. Null for none.
     */
    private void removeParts(Level level, BlockPos controller, Direction facing, @Nullable BlockPos skip) {
        List<BlockPos> toBreak = new ArrayList<>();

        // collect all parts
        for (BlockPos local : getLayoutOffsets()) {
            toBreak.add(controller.offset(rotate(facing, local)));
        }
        toBreak.add(controller);

        for (BlockPos p : toBreak) {
            if (!p.equals(skip) && isPartOf(level, p, controller, facing)) {
                level.setBlock(p, level.getFluidState(p).createLegacyBlock(), 3);
            }
        }
    }

    /**
     * @param pos A position in the layout of the instrument controlled at {@code controller}
     * @return Whether the block there is a part of that instrument, whose controller may already be gone
     */
    private boolean isPartOf(Level level, BlockPos pos, BlockPos controller, Direction facing) {
        final BlockState state = level.getBlockState(pos);
        if (!state.is(this) || state.getValue(FACING) != facing)
            return false;

        final BlockPos partController = findController(level, pos, state);
        return partController == null || partController.equals(controller);
    }

    /**
     * Finds the controller of a part by the instrument's layout and the direction it faces,
     * so the parts stay together however the instrument is moved, copied or rotated
     * @param state The state of the part, which may already be gone from {@code pos}
     * @return The position of the controller, which is {@code pos} for the controller itself. Null if there is none.
     */
    protected @Nullable BlockPos findController(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.getValue(PART) == Part.CONTROLLER)
            return pos.immutable();

        final Direction facing = state.getValue(FACING);
        for (BlockPos local : getLayoutOffsets()) {
            final BlockPos candidate = pos.subtract(rotate(facing, local));
            final BlockState candidateState = level.getBlockState(candidate);

            if (candidateState.is(this) && candidateState.getValue(PART) == Part.CONTROLLER
                    && candidateState.getValue(FACING) == facing)
                return candidate;
        }

        return null;
    }

    /**
     * @return The position of the controller of the part at {@code pos}, or {@code pos} itself if there is none
     */
    public BlockPos getController(Level level, BlockPos pos) {
        final BlockState state = level.getBlockState(pos);
        final BlockPos controller = state.is(this) ? findController(level, pos, state) : null;
        return (controller != null) ? controller : pos;
    }

    @Override
    public BlockPos getInstrumentPos(Level level, BlockPos pos) {
        return getController(level, pos);
    }

    protected BlockPos rotate(Direction facing, BlockPos local) {
        return switch (facing) {
            case NORTH -> new BlockPos(local.getX(), local.getY(), local.getZ());
            case SOUTH -> new BlockPos(-local.getX(), local.getY(), -local.getZ());
            case WEST  -> new BlockPos(local.getZ(), local.getY(), -local.getX());
            case EAST  -> new BlockPos(-local.getZ(), local.getY(), local.getX());
            default -> throw new IllegalStateException("Unexpected value: " + facing);
        };
    }
}