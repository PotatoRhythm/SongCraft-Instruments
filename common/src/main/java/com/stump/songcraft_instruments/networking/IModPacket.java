package com.stump.songcraft_instruments.networking;

import com.stump.songcraft_instruments.platform.network.PacketContext;
import net.minecraft.network.FriendlyByteBuf;

public interface IModPacket {
    public default void write(final FriendlyByteBuf buf) {}
    /**
     * Handles the packet on the server. Those sent to clients are handled by
     * {@link com.stump.songcraft_instruments.client.networking.ClientPacketHandlers} instead,
     * for servers have none of the client's classes
     */
    public default void handle(final PacketContext context) {
        throw new UnsupportedOperationException(getClass().getName() + " isn't sent to servers");
    }
}
