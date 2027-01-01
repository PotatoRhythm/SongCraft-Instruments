package com.stump.songcraft_instruments.networking.packet.instrument.s2c;

import com.stump.songcraft_instruments.capability.InstrumentSettings;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Tells a client how a player it sees has set up the instrument they are playing
 */
public class S2CInstrumentSettingsPacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_CLIENT;

    public final int playerId;
    public final InstrumentSettings settings;

    public S2CInstrumentSettingsPacket(final int playerId, final InstrumentSettings settings) {
        this.playerId = playerId;
        this.settings = settings;
    }
    public S2CInstrumentSettingsPacket(final FriendlyByteBuf buf) {
        playerId = buf.readVarInt();
        settings = new InstrumentSettings(buf);
    }

    @Override
    public void write(final FriendlyByteBuf buf) {
        buf.writeVarInt(playerId);
        settings.write(buf);
    }
}
