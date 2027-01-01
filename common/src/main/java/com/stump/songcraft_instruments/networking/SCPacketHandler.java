package com.stump.songcraft_instruments.networking;

import com.mojang.logging.LogUtils;
import com.stump.songcraft_instruments.networking.packet.*;
import com.stump.songcraft_instruments.networking.packet.instrument.c2s.*;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.*;
import com.stump.songcraft_instruments.networking.packet.record.*;
import com.stump.songcraft_instruments.platform.Services;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.platform.network.PacketType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class SCPacketHandler {
    private static final Logger LOGGER = LogUtils.getLogger();

    @SuppressWarnings("unchecked")
    public static final List<Class<IModPacket>> ACCEPTABLE_PACKETS = List.of(new Class[] {
        NotifyInstrumentOpenPacket.class,
        C2SNoteSoundPacket.class, S2CNoteSoundPacket.class,
        C2SDampenNotesPacket.class, S2CDampenNotesPacket.class,
        OpenInstrumentPacket.class, CloseInstrumentPacket.class,
        C2SHeldNoteSoundPacket.class, S2CHeldNoteSoundPacket.class,
        LooperRecordStatePacket.class,
        S2CLooperParticlePacket.class, C2SColorSetAcceptPacket.class, C2SActiveColorSetPacket.class, C2SInstrumentVolumePacket.class,
        C2SAllaySoundTypePacket.class,
        S2CColorSetAddPacket.class, S2CColorSetConfirmationPacket.class,
        S2CLooperDampenPacket.class,
        C2SNoteReleasePacket.class, S2CNoteReleasePacket.class,
        // Sync stuff
        DoesLooperExistPacket.class, LooperUnplayablePacket.class, SyncModTagPacket.class,
        LooperPlayStatePacket.class, LooperConnectionsPacket.class, LooperRestartPacket.class,
        // Record files
        S2CRecordFilePartPacket.class, C2SRecordFilePartPacket.class,
        S2CRecordImportRequestPacket.class, S2CRecordFilesListPacket.class,
        // How others have set up their instruments
        C2SInstrumentSettingsPacket.class, S2CInstrumentSettingsPacket.class
    });

    /**
     * Has to match between the server and the client
     */
    public static final String PROTOCOL_VERSION = "1.4.0";

    private static final Map<Class<? extends IModPacket>, Consumer<IModPacket>> CLIENT_HANDLERS = new HashMap<>();

    /**
     * Sets what the client does with a type of packet sent to it. Called by the client only
     */
    @SuppressWarnings("unchecked")
    public static <T extends IModPacket> void setClientHandler(final Class<T> packetType, final Consumer<T> handler) {
        CLIENT_HANDLERS.put(packetType, (Consumer<IModPacket>) handler);
    }
    /**
     * Handles a packet the server sent to this client
     */
    public static void handleOnClient(final IModPacket packet) {
        final Consumer<IModPacket> handler = CLIENT_HANDLERS.get(packet.getClass());
        if (handler == null)
            throw new IllegalStateException("The client has no handler for " + packet.getClass().getName());
        handler.accept(packet);
    }

    public static void registerPackets() {
        for (final Class<IModPacket> packetType : ACCEPTABLE_PACKETS)
            registerPacket(packetType);
    }
    private static <T extends IModPacket> void registerPacket(final Class<T> packetType) {
        final PacketDirection direction;
        try {
            direction = (PacketDirection) packetType.getField("NETWORK_DIRECTION").get(null);
        } catch (Exception e) {
            LOGGER.error(
                "Error registering packet of type " + packetType.getName()
                    + ". Make sure to have a NETWORK_DIRECTION static field of type PacketDirection.",
                e
            );
            return;
        }

        Services.NETWORK.register(new PacketType<>(packetType, direction));
    }


    public static void sendToServer(final IModPacket packet) {
        Services.NETWORK.sendToServer(packet);
    }
    public static void sendToClient(final IModPacket packet, final ServerPlayer player) {
        Services.NETWORK.sendToClient(packet, player);
    }
    public static void sendToTracking(final IModPacket packet, final ServerLevel level, final BlockPos pos) {
        Services.NETWORK.sendToTracking(packet, level, pos);
    }
    public static void sendToTrackingEntityAndSelf(final IModPacket packet, final ServerPlayer player) {
        Services.NETWORK.sendToTrackingEntityAndSelf(packet, player);
    }
}
