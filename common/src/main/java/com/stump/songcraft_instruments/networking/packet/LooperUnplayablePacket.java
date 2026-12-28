package com.stump.songcraft_instruments.networking.packet;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import net.minecraft.network.FriendlyByteBuf;

/**
 * A packet telling the client, who just attempted
 * to record into a looper - that they cannot.
 */
public class LooperUnplayablePacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_CLIENT;
    
    public LooperUnplayablePacket() {}
    public LooperUnplayablePacket(final FriendlyByteBuf buf) {}
}
