package com.stump.songcraft_instruments.event;

import com.stump.songcraft_instruments.block.blockentity.looper.LooperConnections;
import com.stump.songcraft_instruments.capability.InstrumentOpenProvider;
import com.stump.songcraft_instruments.item.InstrumentItem;
import com.stump.songcraft_instruments.networking.packet.instrument.util.InstrumentPacketUtil;
import com.stump.songcraft_instruments.util.LooperRecordStateUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public abstract class ServerEvents {
    private static final int MAX_BLOCK_INSTRUMENT_DIST = 6;
    
    public static void onServerTick(final ServerLevel level) {
        level.players().forEach((player) -> {
            if (shouldAbruptlyClose(player))
                InstrumentPacketUtil.setInstrumentClosed(player);
        });
    }

    public static void onPlayerLeave(final ServerPlayer player) {
        InstrumentPacketUtil.setInstrumentClosed(player);
    }

    public static void onInstrumentClosedStateClosed(final InstrumentOpenStateChangedEvent event) {
        if (event.player.level().isClientSide)
            return;

        if (!event.isOpen) {
            LooperRecordStateUtil.handle((ServerPlayer) event.player, event.hand, false, true);

            // A group recording ends once every participant has had their instrument closed for a few seconds
            LooperConnections.getConnectedLooper(event.player)
                .ifPresent((lbe) -> lbe.session().onParticipantLeft(event.player.getUUID()));
        }
    }


    private static boolean shouldAbruptlyClose(final Player player) {
        if (!InstrumentOpenProvider.isOpen(player))
            return false;

        if (InstrumentOpenProvider.isItem(player)) {
            // Close instrument item if it is no longer in their hands
            final InteractionHand hand = InstrumentOpenProvider.getHand(player);
            if (hand == null)
                return true;

            final ItemStack handItem = player.getItemInHand(hand);
            // This is done like so because there is no event (that I know of) for when an item is moved/removed
            return !(handItem.getItem() instanceof InstrumentItem);
        } else {
            // Close an instrument block if the player is too far away
            return !InstrumentOpenProvider.getBlockPos(player)
                .closerToCenterThan(player.position(), MAX_BLOCK_INSTRUMENT_DIST);
        }
    }

}
