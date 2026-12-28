package com.stump.songcraft_instruments.networking.packet.instrument.s2c;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import net.minecraft.network.FriendlyByteBuf;

public class S2CDampenNotesPacket implements IModPacket {

    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_CLIENT;

    public final int initiatorId;

    public S2CDampenNotesPacket(int initiatorId) {
        this.initiatorId = initiatorId;
    }

    public S2CDampenNotesPacket(FriendlyByteBuf buf) {
        this.initiatorId = buf.readInt();
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeInt(initiatorId);
    }
}
