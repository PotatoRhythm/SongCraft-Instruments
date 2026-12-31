package com.stump.songcraft_instruments.platform.network;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.util.CommonUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;

/**
 * A type of packet the mod sends
 * @param type The packet's class. Has a constructor reading the packet from a {@link FriendlyByteBuf}
 * @param constructor That constructor
 */
public record PacketType<T extends IModPacket>(Class<T> type, PacketDirection direction, Constructor<T> constructor) {
    public PacketType(final Class<T> type, final PacketDirection direction) {
        this(type, direction, CommonUtil.getExpectedConstructor(type, FriendlyByteBuf.class));
    }

    /**
     * @return The packet read, or null if it could not be
     */
    public @Nullable T read(final FriendlyByteBuf buf) {
        try {
            return constructor.newInstance(buf);
        } catch (Exception e) {
            PacketProblems.log("Error constructing packet of type " + type.getName(), e);
            return null;
        }
    }

    /**
     * Handles a packet received, on the main thread
     * @param packet The packet, or null if it could not be read
     */
    public void handle(final @Nullable T packet, final PacketContext context) {
        final ServerPlayer sender = context.sender();
        final String from = (sender == null) ? "" : (" from " + sender.getGameProfile().getName());

        // Could not be read. Why is logged above, where who sent it isn't known yet
        if (packet == null) {
            PacketProblems.log("Ignored an unreadable packet of type " + type.getName() + from, null);
            return;
        }

        // Errors thrown while handling would otherwise vanish with the queued task
        try {
            if (direction == PacketDirection.TO_CLIENT)
                SCPacketHandler.handleOnClient(packet);
            else
                packet.handle(context);
        } catch (Exception e) {
            PacketProblems.log("Error handling packet of type " + type.getName() + from, e);
        }
    }
}
