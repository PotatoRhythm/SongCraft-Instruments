package com.stump.songcraft_instruments.block.partial;

import com.stump.songcraft_instruments.block.blockentity.DummyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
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
            return name().toLowerCase();
        }
    }

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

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

        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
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

            if (!level.getBlockState(target).canBeReplaced(ctx)) {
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

        List<BlockPos> placed = new ArrayList<>();

        // place dummy blocks
        for (BlockPos local : getLayoutOffsets()) {
            BlockPos target = pos.offset(rotate(facing, local));

            level.setBlock(target, dummyState(state).setValue(WATERLOGGED, isWater(level, target)), 3);
            placed.add(target);
        }

        // link dummies to controller
        for (BlockPos p : placed) {
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof DummyBlockEntity dummy) {
                dummy.setControllerPos(pos);
            }
        }

        BlockEntity be = level.getBlockEntity(pos);

        if (be instanceof InstrumentBlockEntity instrument) {
            CompoundTag tag = stack.getTag();

            if (tag != null && tag.contains("DyeColor")) {
                instrument.setDyeColor(tag.getInt("DyeColor"));
            }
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
        breakMultiblock(level, pos, player);
        super.playerWillDestroy(level, pos, state, player);
    }

    private void breakMultiblock(Level level, BlockPos pos, Player player) {
        BlockPos controller = getController(level, pos);
        BlockState controllerState = level.getBlockState(controller);
        if (!controllerState.is(this)) return;

        if (!ACTIVE_BREAKS.add(controller)) return;

        try {
            // drop item once
            if (player != null && !player.isCreative() && !level.isClientSide)
                dropInstrument(level, controller);

            removeParts(level, controller, controllerState.getValue(FACING), null);
        } finally {
            ACTIVE_BREAKS.remove(controller);
        }
    }

    /**
     * When a part is removed other than by a player (an explosion, a command or another mod),
     * the rest of the instrument goes with it, so no half instrument is left behind.
     * The instrument drops once: by its loot table if the controller itself was destroyed, or here otherwise.
     */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock()))
            breakRestOfMultiblock(level, pos, state);

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    private void breakRestOfMultiblock(Level level, BlockPos removedPos, BlockState removedState) {
        final BlockPos controller = getController(level, removedPos);

        // Already being broken as a whole
        if (!ACTIVE_BREAKS.add(controller)) return;

        try {
            final boolean controllerRemoved = controller.equals(removedPos);
            final BlockState controllerState = controllerRemoved ? removedState : level.getBlockState(controller);
            final boolean controllerStands = !controllerRemoved && isPartOf(level, controller, controller);

            if (controllerStands && level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS))
                dropInstrument(level, controller);

            final Direction facing = controllerState.is(this)
                ? controllerState.getValue(FACING)
                : removedState.getValue(FACING);
            removeParts(level, controller, facing, removedPos);
        } finally {
            ACTIVE_BREAKS.remove(controller);
        }
    }

    /**
     * Pops the instrument's item, keeping its dye, at the controller
     */
    private void dropInstrument(Level level, BlockPos controller) {
        ItemStack stack = new ItemStack(getDropItem());

        BlockEntity be = level.getBlockEntity(controller);

        if (be instanceof InstrumentBlockEntity instrument) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putInt("DyeColor", instrument.getDyeColor());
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
            if (!p.equals(skip) && isPartOf(level, p, controller)) {
                level.setBlock(p, level.getFluidState(p).createLegacyBlock(), 3);
            }
        }
    }

    /**
     * @return Whether the block at {@code pos} is a part of the instrument controlled at {@code controller}
     */
    private boolean isPartOf(Level level, BlockPos pos, BlockPos controller) {
        final BlockState state = level.getBlockState(pos);
        if (!state.is(this))
            return false;

        return (state.getValue(PART) == Part.CONTROLLER)
            ? pos.equals(controller)
            : controller.equals(getController(level, pos));
    }

    public BlockPos getController(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);

        if (be instanceof DummyBlockEntity dummy) {
            BlockPos controller = dummy.getControllerPos();
            if (controller != null)
                return controller;
        }

        return pos;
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