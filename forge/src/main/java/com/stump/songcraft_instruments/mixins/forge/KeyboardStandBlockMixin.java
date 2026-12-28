package com.stump.songcraft_instruments.mixins.forge;

import com.stump.songcraft_instruments.block.KeyboardStandBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Lets players break just the keyboard off its stand
 */
@Mixin(KeyboardStandBlock.class)
public abstract class KeyboardStandBlockMixin extends Block {
    private KeyboardStandBlockMixin(final Properties properties) {
        super(properties);
    }

    // Overrides Forge's
    @Override
    public boolean onDestroyedByPlayer(final BlockState state, final Level level, final BlockPos pos, final Player player,
                                       final boolean willHarvest, final FluidState fluid) {
        return !KeyboardStandBlock.takeKeyboard(state, level, pos, player)
            && super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }
}
