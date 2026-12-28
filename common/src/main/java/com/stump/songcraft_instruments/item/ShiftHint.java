package com.stump.songcraft_instruments.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Tooltips that only show in full while shift is held
 */
public final class ShiftHint {
    private static BooleanSupplier shiftDown = () -> false;

    private ShiftHint() {}

    /** Called by the client, as only it has a keyboard to look at */
    public static void setShiftDown(final BooleanSupplier isDown) {
        shiftDown = isDown;
    }

    /**
     * Adds the hint to hold shift, or to let go of it, to the tooltip
     * @return Whether shift is held, and the rest of the tooltip is to be shown
     */
    static boolean addTo(final List<Component> tooltip) {
        final boolean isDown = shiftDown.getAsBoolean();
        tooltip.add(
            Component.translatable(isDown ? "item.shift.hint.hide" : "item.shift.hint.show")
                .withStyle(ChatFormatting.YELLOW)
        );
        return isDown;
    }
}
