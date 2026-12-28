package com.stump.songcraft_instruments.mixins.fabric;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.stump.songcraft_instruments.block.LooperBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Has redstone wire connect to the side of loopers that takes it
 */
@Mixin(RedStoneWireBlock.class)
public abstract class RedStoneWireBlockMixin {
    @ModifyReturnValue(
        method = "shouldConnectTo(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z",
        at = @At("RETURN")
    )
    private static boolean songcraft_instruments$shouldConnectTo(final boolean original, final BlockState state,
                                                                 final @Nullable Direction direction) {
        return (state.getBlock() instanceof LooperBlock looper) ? looper.canConnectRedstone(state, null, null, direction) : original;
    }
}
