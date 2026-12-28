package com.stump.songcraft_instruments.networking.packet.instrument.c2s;

import com.stump.songcraft_instruments.capability.RecordingCapabilityProvider;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tells the server the colors of the player's active particle color set,
 * so looper recordings can show performers' names in their colors.
 */
public class C2SActiveColorSetPacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_SERVER;
    private static final int MAX_COLORS = 64;

    private final int[] colors;

    public C2SActiveColorSetPacket(final int[] colors) {
        this.colors = colors;
    }
    public C2SActiveColorSetPacket(final FriendlyByteBuf buf) {
        colors = buf.readVarIntArray(MAX_COLORS);
    }

    @Override
    public void write(final FriendlyByteBuf buf) {
        buf.writeVarIntArray(colors);
    }

    @Override
    public void handle(final PacketContext context) {
        final ServerPlayer player = context.getSender();
        if (player != null)
            RecordingCapabilityProvider.setParticleColors(player, colors);
    }
}
