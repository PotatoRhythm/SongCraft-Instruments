package com.stump.songcraft_instruments.capability;

import com.stump.songcraft_instruments.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Reads and sets the instrument a player has open
 * @see com.stump.songcraft_instruments.platform.IPlatform#getInstrumentOpen
 */
public final class InstrumentOpenProvider {

    private InstrumentOpenProvider() {}

    public static void setOpen(final Player player, final BlockPos pos) {
        ifPresent(player, (instrumentOpen) ->
            instrumentOpen.setOpen(pos)
        );
    }
    public static void setOpen(Player player, InteractionHand hand) {
        ifPresent(player, (instrumentOpen) ->
            instrumentOpen.setOpen(hand)
        );
    }
    public static void setClosed(Player player) {
        ifPresent(player, InstrumentOpen::setClosed);
    }

    public static boolean isOpen(final Player player) {
        return getInstrumentOpen(player, InstrumentOpen::isOpen, false);
    }
    public static boolean isItem(final Player player) {
        return getInstrumentOpen(player, InstrumentOpen::isItem, false);
    }

    public static BlockPos getBlockPos(final Player player) {
        return getInstrumentOpen(player, InstrumentOpen::getBlockPos, null);
    }
    /**
     * @return Where the sounds of the player's instrument come from: the player for a held instrument,
     * otherwise its block. Still the last instrument's position after it is closed.
     */
    public static BlockPos getSoundSourcePos(final Player player) {
        return isItem(player) ? player.blockPosition() : getBlockPos(player);
    }
    public static InteractionHand getHand(final Player player) {
        return getInstrumentOpen(player, InstrumentOpen::getHand, null);
    }

    private static <T> T getInstrumentOpen(Player player, Function<InstrumentOpen, T> ifExists, T elseVal) {
        final InstrumentOpen data = Services.PLATFORM.getInstrumentOpen(player);
        return (data == null) ? elseVal : ifExists.apply(data);
    }
    private static void ifPresent(final Player player, final Consumer<InstrumentOpen> action) {
        final InstrumentOpen data = Services.PLATFORM.getInstrumentOpen(player);
        if (data != null)
            action.accept(data);
    }
}
