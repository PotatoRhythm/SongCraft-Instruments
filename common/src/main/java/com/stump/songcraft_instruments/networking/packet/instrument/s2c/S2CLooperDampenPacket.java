package com.stump.songcraft_instruments.networking.packet.instrument.s2c;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.network.FriendlyByteBuf;

public class S2CLooperDampenPacket implements IModPacket {

    public static final PacketDirection NETWORK_DIRECTION =
            PacketDirection.TO_CLIENT;

    public final InitiatorID initiatorID;

    public S2CLooperDampenPacket(InitiatorID initiatorID) {
        this.initiatorID = initiatorID;
    }

    public S2CLooperDampenPacket(FriendlyByteBuf buf) {
        this.initiatorID = InitiatorID.readFromNetwork(buf);
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        initiatorID.writeToNetwork(buf);
    }
}
