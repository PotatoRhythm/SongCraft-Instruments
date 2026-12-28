package com.stump.songcraft_instruments.fabric;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Keeps players whose version of the mod sends other packets than the server's from joining, as Forge does by itself.
 * Those without the mod are left to Fabric, which turns them away for the blocks and items they lack.
 */
public final class ProtocolCheck {
    public static final ResourceLocation CHANNEL = new ResourceLocation(SCInstrumentMod.MODID, "protocol");

    private ProtocolCheck() {}

    static void register() {
        ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, synchronizer) ->
            sender.sendPacket(CHANNEL, write())
        );
        ServerLoginNetworking.registerGlobalReceiver(CHANNEL, (server, handler, understood, buf, synchronizer, sender) -> {
            if (!understood)
                return;

            final String protocol = buf.readUtf(), version = buf.readUtf();
            if (protocol.equals(SCPacketHandler.PROTOCOL_VERSION))
                return;

            // The login waits for this, or else the player could still join for a moment before they're turned away
            synchronizer.waitFor(server.submit(() -> handler.disconnect(Component.literal(
                "Your version of SongCraft Instruments (" + version + ") doesn't work with the server's (" + getVersion() + ")"
            ))));
        });
    }

    /**
     * @return What both the server and the client send: the version of the packets, and that of the mod to show
     */
    public static FriendlyByteBuf write() {
        final FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeUtf(SCPacketHandler.PROTOCOL_VERSION);
        buf.writeUtf(getVersion());
        return buf;
    }

    private static String getVersion() {
        return FabricLoader.getInstance().getModContainer(SCInstrumentMod.MODID)
            .map((mod) -> mod.getMetadata().getVersion().getFriendlyString())
            .orElse("unknown");
    }
}
