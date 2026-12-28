package com.stump.songcraft_instruments.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/**
 * An item used on a block before the block itself is, whether or not the player is sneaking
 */
public interface UseFirstItem {
    /**
     * Overrides a method of Forge's items there, which is what calls it. Called on both the client and the server.
     * @return The interaction's result, or {@link InteractionResult#PASS} to go on using the block
     */
    InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context);
}
