package com.stump.songcraft_instruments.networking.packet.instrument.c2s;

import com.stump.songcraft_instruments.block.blockentity.looper.LooperConnections;
import com.stump.songcraft_instruments.block.util.LooperSessionState;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.NoteRateLimit;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.S2CDampenNotesPacket;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.networking.packet.instrument.util.SustainedNotes;
import com.stump.songcraft_instruments.util.SpeakerUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public class C2SDampenNotesPacket implements IModPacket {

    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_SERVER;

    private final int initiatorId;

    public C2SDampenNotesPacket(int initiatorId) {
        this.initiatorId = initiatorId;
    }

    public C2SDampenNotesPacket(FriendlyByteBuf buf) {
        this.initiatorId = buf.readInt();
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeInt(initiatorId);
    }

    @Override
    public void handle(PacketContext context) {
        final ServerPlayer player = context.getSender();

        if (player == null || !NoteRateLimit.tryStop(player))
            return;

        // Participants dampening any instrument
        LooperConnections.getGroupSessionLooper(player)
            .filter((looper) -> looper.session().getState() == LooperSessionState.RECORDING)
            .filter((looper) -> looper.session().isInRecordRange(player))
            .ifPresent((looper) -> looper.writer().writeDampen(looper.getTicks(), player.getUUID()));

        // Dampening doesn't send individual releases, so release the player's held notes on their speakers too
        SpeakerUtil.releaseHeldNotes(player);
        SustainedNotes.forget(player);

        SCPacketHandler.sendToTrackingEntityAndSelf(
                new S2CDampenNotesPacket(player.getId()),
                player
        );
    }
}