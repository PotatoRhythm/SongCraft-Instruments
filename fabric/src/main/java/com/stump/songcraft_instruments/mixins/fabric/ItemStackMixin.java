package com.stump.songcraft_instruments.mixins.fabric;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.stump.songcraft_instruments.item.record.WritableRecordItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Has records stack only until they're burned
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @ModifyReturnValue(method = "getMaxStackSize", at = @At("RETURN"))
    private int songcraft_instruments$getMaxStackSize(final int original) {
        final ItemStack stack = (ItemStack) (Object) this;
        return (stack.getItem() instanceof WritableRecordItem item) ? item.getMaxStackSize(stack) : original;
    }
}
