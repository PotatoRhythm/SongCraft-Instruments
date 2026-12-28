package com.stump.songcraft_instruments.networking.packet.instrument.c2s;

import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.networking.packet.instrument.util.NoteSoundPacketUtil;
import com.stump.songcraft_instruments.sound.NoteSound;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * A C2S packet notifying the server that a
 * specific {@link NoteSound} should be played in the level
 */
public class C2SNoteSoundPacket extends C2SNotePacket<NoteSound> {

    public C2SNoteSoundPacket(NoteSound sound, NoteSoundMetadata meta) {
        super(sound, meta);
    }
    public C2SNoteSoundPacket(FriendlyByteBuf buf) {
        super(buf);
    }

    @Override
    protected void writeSound(FriendlyByteBuf buf) {
        sound.writeToNetwork(buf);
    }
    @Override
    protected NoteSound readSound(FriendlyByteBuf buf) {
        return NoteSound.readFromNetwork(buf);
    }

    protected void sendPlayNotePackets(final ServerPlayer player, final NoteSoundMetadata meta) {
        NoteSoundPacketUtil.sendPlayerPlayNotePackets(player, sound, meta);
    }
}