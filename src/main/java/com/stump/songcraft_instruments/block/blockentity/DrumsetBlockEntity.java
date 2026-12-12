package com.stump.songcraft_instruments.block.blockentity;

import com.stump.songcraft_instruments.block.blockentity.drumset.DrumsetMotion;
import com.stump.songcraft_instruments.block.partial.InstrumentBlockEntity;
import com.stump.songcraft_instruments.block.partial.MultiblockInstrumentBlock;
import com.stump.songcraft_instruments.render.util.InstrumentDyeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Optional;

public class DrumsetBlockEntity extends InstrumentBlockEntity implements GeoBlockEntity {

    private final AnimatableInstanceCache cache =
            GeckoLibUtil.createInstanceCache(this);

    /** How the drumset's parts are moving to the notes played on it */
    private final DrumsetMotion motion = new DrumsetMotion();
    /**
     * Where each cymbal sits in the drumset's model, in blocks, as measured by its renderer;
     * null until it was first rendered
     */
    private final Vec3[] cymbalCenters = new Vec3[DrumsetMotion.CYMBAL_COUNT];

    public DrumsetBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRUMSET.get(), pos, state);
    }

    /** The drum shells start out black */
    public static final int DEFAULT_DYE_COLOR = InstrumentDyeColors.getColor(DyeColor.BLACK);

    @Override
    public int getDefaultDyeColor() {
        return DEFAULT_DYE_COLOR;
    }

    public DrumsetMotion getMotion() {
        return motion;
    }


    /**
     * Notes where the given cymbal sits in the drumset's model, before it is turned to face its way
     * @param center The cymbal's center, in blocks from the bottom center of the drumset's main block
     */
    public void setCymbalCenter(final int cymbal, final Vec3 center) {
        cymbalCenters[cymbal] = center;
    }

    /**
     * @return Where the given cymbal is in the world, if the drumset was rendered yet
     */
    public Optional<Vec3> getCymbalPosition(final int cymbal) {
        final Vec3 center = cymbalCenters[cymbal];
        if (center == null)
            return Optional.empty();

        // Turned the way the renderer turns the model to face the drumset's way
        final BlockState state = getBlockState();
        final Direction facing = state.hasProperty(MultiblockInstrumentBlock.FACING)
            ? state.getValue(MultiblockInstrumentBlock.FACING)
            : Direction.NORTH;

        final float turn = (float) Math.toRadians(switch (facing) {
            case SOUTH -> 180;
            case WEST -> 90;
            case EAST -> 270;
            default -> 0;
        });

        return Optional.of(center.yRot(turn).add(Vec3.atBottomCenterOf(getBlockPos())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }
}
