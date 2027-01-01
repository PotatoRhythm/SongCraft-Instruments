package com.stump.songcraft_instruments.capability;

import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.NotifyInstrumentOpenPacket;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.S2CInstrumentSettingsPacket;
import com.stump.songcraft_instruments.platform.Services;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public class ModCapabilities {

    /**
     * Keeps looper connections across respawns
     */
    public static void copyOnRespawn(final Player original, final Player respawned) {
        final RecordingCapability oldData = Services.PLATFORM.getRecordingData(original),
            newData = Services.PLATFORM.getRecordingData(respawned);
        if ((oldData != null) && (newData != null))
            newData.copyFrom(oldData);
    }


    /**
     * Tells a player of the instrument another has open and how it's set up, as they come to see them.
     * Nothing is sent for those without one, since that's how players start out on the client.
     */
    public static void onStartTracking(final Player target, final ServerPlayer tracker) {
        if (InstrumentOpenProvider.isOpen(target))
            notifyOpenStateToPlayer(target, tracker);

        final InstrumentSettings settings = RecordingCapabilityProvider.getInstrumentSettings(target);
        if (settings != null)
            SCPacketHandler.sendToClient(new S2CInstrumentSettingsPacket(target.getId(), settings), tracker);
    }

    private static void notifyOpenStateToPlayer(final Player player, final ServerPlayer target) {
        final NotifyInstrumentOpenPacket packet;

        if (InstrumentOpenProvider.isItem(player)) {
            packet = new NotifyInstrumentOpenPacket(
                player.getUUID(),
                InstrumentOpenProvider.getHand(player)
            );
        } else {
            packet = new NotifyInstrumentOpenPacket(
                player.getUUID(),
                InstrumentOpenProvider.getBlockPos(player)
            );
        }

        SCPacketHandler.sendToClient(packet, target);
    }
    
}
