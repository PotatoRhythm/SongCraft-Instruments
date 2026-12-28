package com.stump.songcraft_instruments.platform.network;

import com.mojang.logging.LogUtils;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.util.CommonUtil;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.reflect.Constructor;

/**
 * A type of packet the mod sends
 * @param type The packet's class. Has a constructor reading the packet from a {@link FriendlyByteBuf}
 * @param constructor That constructor
 */
public record PacketType<T extends IModPacket>(Class<T> type, PacketDirection direction, Constructor<T> constructor) {
    private static final Logger LOGGER = LogUtils.getLogger();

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
            LOGGER.error("Error constructing packet of type {}", type.getName(), e);
            return null;
        }
    }

    /**
     * Handles a packet received, on the main thread
     * @param packet The packet, or null if it could not be read
     */
    public void handle(final @Nullable T packet, final PacketContext context) {
        // Could not be read; already logged above
        if (packet == null)
            return;

        // Errors thrown while handling would otherwise vanish with the queued task
        try {
            if (direction == PacketDirection.TO_CLIENT)
                SCPacketHandler.handleOnClient(packet);
            else
                packet.handle(context);
        } catch (Exception e) {
            LOGGER.error("Error handling packet of type {}", type.getName(), e);
        }
    }
}
