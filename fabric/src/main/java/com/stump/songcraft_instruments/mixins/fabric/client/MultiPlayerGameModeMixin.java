package com.stump.songcraft_instruments.mixins.fabric.client;

import com.stump.songcraft_instruments.block.KeyboardStandBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets players break just the keyboard off its stand. The server does so on Fabric's event for it
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "destroyBlock", cancellable = true, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/Block;playerWillDestroy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;)V"))
    private void songcraft_instruments$takeKeyboard(final BlockPos pos, final CallbackInfoReturnable<Boolean> cir) {
        final BlockState state = minecraft.level.getBlockState(pos);
        if ((state.getBlock() instanceof KeyboardStandBlock) && KeyboardStandBlock.takeKeyboard(state, minecraft.level, pos, minecraft.player))
            cir.setReturnValue(false);
    }
}
