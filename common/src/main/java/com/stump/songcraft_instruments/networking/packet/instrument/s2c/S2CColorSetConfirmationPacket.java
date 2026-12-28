package com.stump.songcraft_instruments.networking.packet.instrument.s2c;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import net.minecraft.network.FriendlyByteBuf;

public class S2CColorSetConfirmationPacket implements IModPacket {

    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_CLIENT;

    public final String encoded;

    public S2CColorSetConfirmationPacket(String encoded) {
        this.encoded = encoded;
    }

    public S2CColorSetConfirmationPacket(FriendlyByteBuf buf) {
        this.encoded = buf.readUtf();
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(encoded);
    }
}
