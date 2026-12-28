package com.stump.songcraft_instruments.mixins.fabric;

import com.stump.songcraft_instruments.block.blockentity.LooperBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Has the client only take the volume from what the server sends of a looper, as there's nothing else in there.
 * The game loads that the same way it does saved data; Forge has a method of its own for it.
 */
@Mixin(LooperBlockEntity.class)
public abstract class LooperBlockEntityMixin extends BlockEntity {
    private LooperBlockEntityMixin(final BlockEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private void songcraft_instruments$loadUpdate(final CompoundTag tag, final CallbackInfo ci) {
        if ((level == null) || !level.isClientSide)
            return;

        ((LooperBlockEntity) (Object) this).handleUpdateTag(tag);
        ci.cancel();
    }
}
