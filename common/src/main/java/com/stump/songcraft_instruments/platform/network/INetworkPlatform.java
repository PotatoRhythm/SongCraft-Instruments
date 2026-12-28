package com.stump.songcraft_instruments.platform.network;

import com.stump.songcraft_instruments.networking.IModPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sends the mod's packets the way the mod loader does
 */
public interface INetworkPlatform {
    /**
     * Makes a type of packet known. Called in the same order on both the client and the server.
     */
    <T extends IModPacket> void register(PacketType<T> type);

    void sendToServer(IModPacket packet);
    void sendToClient(IModPacket packet, ServerPlayer player);

    /** Sends to every player that has the chunk at the given position loaded */
    void sendToTracking(IModPacket packet, ServerLevel level, BlockPos pos);
    /** Sends to every player that sees the given player, and that player */
    void sendToTrackingEntityAndSelf(IModPacket packet, ServerPlayer player);
}
