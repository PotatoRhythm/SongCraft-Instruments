package com.stump.songcraft_instruments.block.blockentity;

import com.stump.songcraft_instruments.block.partial.InstrumentBlockEntity;
import com.stump.songcraft_instruments.block.partial.MultiblockInstrumentBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A part of a {@link MultiblockInstrumentBlock} other than its controller, which it finds by the instrument's layout
 * (see {@link MultiblockInstrumentBlock#getController}). It keeps no position of it, which would point to the wrong place
 * once the instrument is moved or copied.
 */
public class DummyBlockEntity extends InstrumentBlockEntity {

    public DummyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DUMMY.get(), pos, state);
    }
}