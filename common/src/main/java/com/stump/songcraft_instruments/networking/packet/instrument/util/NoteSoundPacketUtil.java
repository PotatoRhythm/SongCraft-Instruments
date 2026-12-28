package com.stump.songcraft_instruments.networking.packet.instrument.util;

import com.stump.songcraft_instruments.event.ModEvents;
import com.stump.songcraft_instruments.event.NoteSoundPlayedEvent;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.S2CNoteSoundPacket;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * A helper class for dealing with {@link NoteSound} packets.
 */
public class NoteSoundPacketUtil {
    private static final S2CNotePacketDelegate<NoteSound, S2CNoteSoundPacket> INIT = S2CNoteSoundPacket::new;

    /**
     * Sends {@link S2CNoteSoundPacket}s in the specified {@link InstrumentPacketUtil#PLAY_DISTANCE}.
     * @param initiator The entity producing the sounds
     * @param sound The sound to initiate
     * @param soundMeta Additional metadata of the used sound
     */
    public static void sendPlayerPlayNotePackets(Entity initiator, NoteSound sound, NoteSoundMetadata soundMeta) {
        firePlayerEvent(initiator, InstrumentPacketUtil.sendPlayerPlayNotePackets(
                initiator, sound, soundMeta, INIT
                )
        );
    }

    public static void sendPlayNotePackets(Level level, NoteSound sound,
            NoteSoundMetadata soundMeta, InitiatorID initiatorID) {
        fireGenericEvent(level, InstrumentPacketUtil.sendPlayNotePackets(
                    level, sound, soundMeta, toReg(initiatorID)
                )
        );
    }

    /**
     * Sends a speaker's relay of a note to everyone in {@link InstrumentPacketUtil#PLAY_DISTANCE}
     * except whoever played it, who already hears their own copy where they are
     * @param source Who played the note (a player or looper)
     */
    public static void sendRelayedNotePackets(Level level, NoteSound sound,
            NoteSoundMetadata soundMeta, InitiatorID source) {
        final List<Player> listeners = InstrumentPacketUtil.noteListeners(level, soundMeta.pos());
        listeners.removeIf((player) -> InitiatorID.fromEntity(player).equals(source));

        fireGenericEvent(level, InstrumentPacketUtil.sendPlayNotePackets(
                    level, sound, soundMeta, toReg(source), listeners
                )
        );
    }

    private static void firePlayerEvent(Entity initiator, S2CNoteSoundPacket packet) {
        ModEvents.post(
            new NoteSoundPlayedEvent(initiator, packet.sound, packet.meta)
        );
    }

    private static void fireGenericEvent(Level level, S2CNoteSoundPacket packet) {
        ModEvents.post(
            new NoteSoundPlayedEvent(level, packet.sound, packet.meta)
        );
    }

    private static S2CNotePacketDelegate<NoteSound, S2CNoteSoundPacket> toReg(
            InitiatorID oInitiatorID) {

        return (initiatorID, sound, meta) ->
                new S2CNoteSoundPacket(initiatorID, Optional.of(oInitiatorID), sound, meta);
    }
}
