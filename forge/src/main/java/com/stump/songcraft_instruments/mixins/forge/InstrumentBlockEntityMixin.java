package com.stump.songcraft_instruments.mixins.forge;

import com.stump.songcraft_instruments.block.partial.InstrumentBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Tells Forge how far an instrument reaches, as it doesn't render block entities out of view
 */
@Mixin(InstrumentBlockEntity.class)
public abstract class InstrumentBlockEntityMixin extends BlockEntity {
    private InstrumentBlockEntityMixin(final BlockEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);
    }

    // Overrides Forge's
    @Override
    public AABB getRenderBoundingBox() {
        final AABB bounds = ((InstrumentBlockEntity) (Object) this).getRenderBounds();
        return (bounds == null) ? super.getRenderBoundingBox() : bounds;
    }
}
