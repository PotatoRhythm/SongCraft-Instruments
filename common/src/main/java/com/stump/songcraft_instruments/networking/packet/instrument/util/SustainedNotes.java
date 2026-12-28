package com.stump.songcraft_instruments.networking.packet.instrument.util;

import com.stump.songcraft_instruments.block.blockentity.speaker.Speaker;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import com.stump.songcraft_instruments.util.SpeakerUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The notes that players are holding, as the server knows them.
 * <p>A player's game releases its own notes, but can't always: it may have crashed, lost its connection
 * or gone to another dimension. The server then does it, or others would keep hearing the notes.</p>
 */
public final class SustainedNotes {
    private record Key(HeldNoteSound sound, int pitch) {}
    /**
     * @param level Where the note was started, and is heard
     * @param speakers The speakers that play it as well
     */
    private record Note(Level level, NoteSoundMetadata meta, List<Speaker> speakers) {}

    private static final Map<UUID, Map<Key, Note>> NOTES = new HashMap<>();

    private SustainedNotes() {}

    public static void onNote(final ServerPlayer player, final HeldNoteSound sound, final NoteSoundMetadata meta,
                              final HeldSoundPhase phase) {
        final Key key = new Key(sound, meta.pitch());

        if (phase == HeldSoundPhase.ATTACK) {
            NOTES.computeIfAbsent(player.getUUID(), (uuid) -> new HashMap<>())
                .put(key, new Note(player.level(), meta, SpeakerUtil.getFromOpenInstrument(player)));
            return;
        }

        final Map<Key, Note> notes = NOTES.get(player.getUUID());
        if ((notes != null) && (notes.remove(key) != null) && notes.isEmpty())
            NOTES.remove(player.getUUID());
    }

    /**
     * Forgets the player's notes, for when they were stopped in another way
     */
    public static void forget(final ServerPlayer player) {
        NOTES.remove(player.getUUID());
    }

    /**
     * Releases every note the player still holds. Called while their instrument still counts as open,
     * so that loopers record the releases.
     */
    public static void releaseAll(final ServerPlayer player) {
        final Map<Key, Note> notes = NOTES.remove(player.getUUID());
        if (notes == null)
            return;

        final InitiatorID initiatorID = InitiatorID.fromEntity(player);
        notes.forEach((key, note) -> {
            if (note.level() == player.level()) {
                HeldNoteSoundPacketUtil.sendPlayerPlayNotePackets(player, key.sound(), note.meta(), HeldSoundPhase.RELEASE);
            } else {
                // Those who hear it are where the player left
                HeldNoteSoundPacketUtil.sendPlayNotePackets(
                    note.level(), key.sound(), note.meta(), HeldSoundPhase.RELEASE, initiatorID
                );
            }

            note.speakers().forEach((speaker) -> speaker.releaseHeldNotesFrom(initiatorID));
        });
    }
}
