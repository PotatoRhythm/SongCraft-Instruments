package com.stump.songcraft_instruments.networking.packet.instrument.c2s;

import com.stump.songcraft_instruments.capability.InstrumentSettings;
import com.stump.songcraft_instruments.capability.RecordingCapabilityProvider;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.S2CInstrumentSettingsPacket;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tells the server how the player has set up the instrument they are playing, to pass on to the players that see them.
 * These are client settings, which the server doesn't otherwise know.
 */
public class C2SInstrumentSettingsPacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_SERVER;

    private final InstrumentSettings settings;

    public C2SInstrumentSettingsPacket(final InstrumentSettings settings) {
        this.settings = settings;
    }
    public C2SInstrumentSettingsPacket(final FriendlyByteBuf buf) {
        settings = new InstrumentSettings(buf);
    }

    @Override
    public void write(final FriendlyByteBuf buf) {
        settings.write(buf);
    }

    @Override
    public void handle(final PacketContext context) {
        final ServerPlayer player = context.getSender();
        if ((player == null) || settings.equals(RecordingCapabilityProvider.getInstrumentSettings(player)))
            return;

        RecordingCapabilityProvider.setInstrumentSettings(player, settings);
        SCPacketHandler.sendToTrackingEntityAndSelf(new S2CInstrumentSettingsPacket(player.getId(), settings), player);
    }
}
