package com.stump.songcraft_instruments.platform.network;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * @param sender The player that sent the packet, or null for packets from the server
 */
public record PacketContext(@Nullable ServerPlayer sender) {
    public @Nullable ServerPlayer getSender() {
        return sender;
    }
}
